package com.smartcampus.service;

import com.smartcampus.dto.FeuilleNotesResponse;
import com.smartcampus.dto.LigneNoteResponse;
import com.smartcampus.dto.ModuleSaisieResponse;
import com.smartcampus.dto.NoteRequest;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Saisie des notes (SMAR-16 / US-11).
 * <ul>
 *   <li>un enseignant ne saisit que les notes de ses propres modules (403 sinon), l'Admin saisit pour tous ;</li>
 *   <li>les notes sont comprises entre 0 et 20 (validees par {@link NoteRequest}) ;</li>
 *   <li>l'etudiant doit etre actif (409) et inscrit dans la filiere du module (400) ;</li>
 *   <li>la moyenne et le statut du module sont calcules par {@link RegleDeliberation}.</li>
 * </ul>
 */
@Service
@Transactional
public class NoteService {

    static final Comparator<Etudiant> ORDRE_ETUDIANTS = Comparator
            .comparing(Etudiant::getNom, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Etudiant::getPrenom, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Etudiant::getId);

    private final NoteRepository noteRepository;
    private final ModuleRepository moduleRepository;
    private final EtudiantRepository etudiantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final RegleDeliberation regleDeliberation;

    public NoteService(NoteRepository noteRepository,
                       ModuleRepository moduleRepository,
                       EtudiantRepository etudiantRepository,
                       UtilisateurRepository utilisateurRepository,
                       RegleDeliberation regleDeliberation) {
        this.noteRepository = noteRepository;
        this.moduleRepository = moduleRepository;
        this.etudiantRepository = etudiantRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.regleDeliberation = regleDeliberation;
    }

    /** Modules dont l'utilisateur peut saisir les notes : tous pour l'Admin, les siens pour un enseignant. */
    @Transactional(readOnly = true)
    public List<ModuleSaisieResponse> modulesSaisissables(String email) {
        Utilisateur acteur = acteur(email);
        List<Module> modules = acteur.getRole() == Role.ADMIN
                ? moduleRepository.findAll(Sort.by("code"))
                : moduleRepository.findByEnseignantIdOrderByCodeAsc(acteur.getId());
        return modules.stream().map(this::toModuleSaisie).toList();
    }

    @Transactional(readOnly = true)
    public FeuilleNotesResponse feuille(Long moduleId, String email) {
        Module module = module(moduleId);
        verifierDroitSaisie(acteur(email), module);

        Map<Long, Note> noteParEtudiant = new HashMap<>();
        noteRepository.findAllByModuleId(moduleId)
                .forEach(note -> noteParEtudiant.put(note.getEtudiant().getId(), note));

        // Etudiants actifs de la filiere + etudiants qui ont deja une note (desactives ou changes de filiere).
        Map<Long, Etudiant> etudiants = new LinkedHashMap<>();
        etudiantRepository.findByFiliereIdAndActifTrue(filiereDu(module).getId())
                .forEach(etudiant -> etudiants.put(etudiant.getId(), etudiant));
        noteParEtudiant.values().forEach(note -> etudiants.putIfAbsent(note.getEtudiant().getId(), note.getEtudiant()));

        List<LigneNoteResponse> lignes = etudiants.values().stream()
                .sorted(ORDRE_ETUDIANTS)
                .map(etudiant -> ligne(etudiant, noteParEtudiant.get(etudiant.getId()), module))
                .toList();
        return new FeuilleNotesResponse(toModuleSaisie(module), lignes);
    }

    /** Cree la note de l'etudiant dans le module, ou la met a jour si elle existe deja. */
    public NoteEnregistree enregistrer(NoteRequest request, String email) {
        Utilisateur acteur = acteur(email);
        Module module = module(request.moduleId());
        verifierDroitSaisie(acteur, module);
        Etudiant etudiant = etudiantRepository.findById(request.etudiantId())
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable"));
        verifierModifiable(etudiant, module);

        Optional<Note> existante = noteRepository.findByEtudiant_IdAndModule_Id(etudiant.getId(), module.getId());
        Note note = existante.orElseGet(() -> new Note(etudiant, module, null, null, acteur));
        note.setNoteCC(request.noteCC());
        note.setNoteExamen(request.noteExamen());
        note.setSaisiePar(acteur);
        Double moyenne = regleDeliberation.moyenneModule(request.noteCC(), request.noteExamen());
        note.setMoyenneModule(moyenne);
        note.setStatutDeliberation(regleDeliberation.statut(moyenne));
        // saveAndFlush : la date de saisie (@PreUpdate) est a jour dans la reponse.
        return new NoteEnregistree(toResponse(noteRepository.saveAndFlush(note)), existante.isEmpty());
    }

    public void supprimer(Long noteId, String email) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note introuvable"));
        verifierDroitSaisie(acteur(email), note.getModule());
        verifierModifiable(note.getEtudiant(), note.getModule());
        noteRepository.delete(note);
    }

    /** Les droits (Admin ou etudiant proprietaire) sont verifies par le controleur. */
    @Transactional(readOnly = true)
    public List<NoteResponse> notesEtudiant(Long etudiantId) {
        if (!etudiantRepository.existsById(etudiantId)) {
            throw new ResourceNotFoundException("Étudiant introuvable");
        }
        return noteRepository.findAllByEtudiantId(etudiantId).stream().map(this::toResponse).toList();
    }

    static void verifierDroitSaisie(Utilisateur acteur, Module module) {
        if (acteur.getRole() == Role.ADMIN) {
            return;
        }
        Enseignant titulaire = module.getEnseignant();
        boolean estTitulaire = acteur.getRole() == Role.ENSEIGNANT
                && titulaire != null
                && titulaire.getId().equals(acteur.getId());
        if (!estTitulaire) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Vous ne pouvez saisir que les notes de vos propres modules (" + module.getCode() + ")");
        }
    }

    private static void verifierModifiable(Etudiant etudiant, Module module) {
        if (!Boolean.TRUE.equals(etudiant.getActif())) {
            throw new ConflictException("Le compte de " + nomComplet(etudiant)
                    + " est désactivé : ses notes ne peuvent plus être modifiées");
        }
        if (!inscritDansLaFiliere(etudiant, module)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, nomComplet(etudiant)
                    + " n'est pas inscrit dans la filière " + filiereDu(module).getCode()
                    + " du module " + module.getCode());
        }
    }

    private static String motifLectureSeule(Etudiant etudiant, Module module) {
        if (!Boolean.TRUE.equals(etudiant.getActif())) {
            return "Compte désactivé";
        }
        if (!inscritDansLaFiliere(etudiant, module)) {
            return "N'est plus inscrit dans la filière " + filiereDu(module).getCode();
        }
        return null;
    }

    private static boolean inscritDansLaFiliere(Etudiant etudiant, Module module) {
        return etudiant.getFiliere() != null && etudiant.getFiliere().getId().equals(filiereDu(module).getId());
    }

    private static Filiere filiereDu(Module module) {
        return module.getSemestre().getFiliere();
    }

    private LigneNoteResponse ligne(Etudiant etudiant, Note note, Module module) {
        String motif = motifLectureSeule(etudiant, module);
        return new LigneNoteResponse(
                etudiant.getId(),
                etudiant.getCne(),
                nomComplet(etudiant),
                motif == null,
                motif,
                note == null ? null : note.getId(),
                note == null ? null : note.getNoteCC(),
                note == null ? null : note.getNoteExamen(),
                note == null ? null : note.getMoyenneModule(),
                note == null ? null : note.getStatutDeliberation(),
                note == null ? null : note.getDateSaisie(),
                note == null ? null : nomCompletOuNull(note.getSaisiePar())
        );
    }

    private ModuleSaisieResponse toModuleSaisie(Module module) {
        Filiere filiere = filiereDu(module);
        return new ModuleSaisieResponse(
                module.getId(),
                module.getCode(),
                module.getIntitule(),
                module.getCoefficient(),
                module.getSemestre().getId(),
                module.getSemestre().getCode(),
                module.getSemestre().getAnneeUniversitaire(),
                filiere.getCode(),
                nomCompletOuNull(module.getEnseignant()),
                etudiantRepository.countByFiliereIdAndActifTrue(filiere.getId()),
                noteRepository.countNotesCompletes(module.getId())
        );
    }

    private NoteResponse toResponse(Note note) {
        Etudiant etudiant = note.getEtudiant();
        Module module = note.getModule();
        return new NoteResponse(
                note.getId(),
                etudiant.getId(),
                nomComplet(etudiant),
                etudiant.getCne(),
                module.getId(),
                module.getCode(),
                module.getIntitule(),
                note.getNoteCC(),
                note.getNoteExamen(),
                note.getMoyenneModule(),
                note.getStatutDeliberation(),
                note.getDateSaisie(),
                nomCompletOuNull(note.getSaisiePar())
        );
    }

    private Module module(Long moduleId) {
        return moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module introuvable"));
    }

    private Utilisateur acteur(String email) {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable"));
    }

    private static String nomComplet(Utilisateur utilisateur) {
        return utilisateur.getPrenom() + " " + utilisateur.getNom();
    }

    private static String nomCompletOuNull(Utilisateur utilisateur) {
        return utilisateur == null ? null : nomComplet(utilisateur);
    }

    /** Resultat d'un enregistrement : {@code creee} distingue une creation (201) d'une mise a jour (200). */
    public record NoteEnregistree(NoteResponse note, boolean creee) {
    }
}
