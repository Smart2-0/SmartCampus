package com.smartcampus.service;

import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.service.RegleDeliberation.MoyenneCoefficient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Construit l'historique academique d'un etudiant (SMAR-10 / US-05) a partir des semestres,
 * modules et notes existants, sans entite supplementaire.
 */
@Service
@Transactional(readOnly = true)
public class HistoriqueAcademiqueService {

    private static final Pattern NUMERO_SEMESTRE = Pattern.compile("(\\d{1,9})");

    private static final Comparator<Semestre> ORDRE_SEMESTRES = Comparator
            .comparing(Semestre::getAnneeUniversitaire)
            .thenComparingInt(HistoriqueAcademiqueService::numeroSemestre)
            .thenComparing(Semestre::getCode)
            .thenComparing(semestre -> semestre.getFiliere().getCode());

    private final EtudiantRepository etudiantRepository;
    private final SemestreRepository semestreRepository;
    private final ModuleRepository moduleRepository;
    private final NoteRepository noteRepository;
    private final RegleDeliberation regleDeliberation;

    public HistoriqueAcademiqueService(EtudiantRepository etudiantRepository,
                                       SemestreRepository semestreRepository,
                                       ModuleRepository moduleRepository,
                                       NoteRepository noteRepository,
                                       RegleDeliberation regleDeliberation) {
        this.etudiantRepository = etudiantRepository;
        this.semestreRepository = semestreRepository;
        this.moduleRepository = moduleRepository;
        this.noteRepository = noteRepository;
        this.regleDeliberation = regleDeliberation;
    }

    /**
     * Les droits (Admin ou etudiant proprietaire) sont verifies par le controleur.
     * Un etudiant desactive reste consultable : son dossier est conserve.
     */
    public HistoriqueAcademiqueResponse historique(Long etudiantId) {
        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Étudiant introuvable"));
        List<Note> notes = noteRepository.findAllByEtudiantId(etudiantId);

        Map<Long, Note> noteParModule = new LinkedHashMap<>();
        notes.forEach(note -> noteParModule.putIfAbsent(note.getModule().getId(), note));

        // Semestres de la filiere actuelle + semestres d'une ancienne filiere ou l'etudiant a des notes.
        Map<Long, Semestre> semestres = new LinkedHashMap<>();
        if (etudiant.getFiliere() != null) {
            semestreRepository.findByFiliereId(etudiant.getFiliere().getId())
                    .forEach(semestre -> semestres.putIfAbsent(semestre.getId(), semestre));
        }
        notes.forEach(note -> {
            Semestre semestre = note.getModule().getSemestre();
            semestres.putIfAbsent(semestre.getId(), semestre);
        });

        List<SemestreHistoriqueResponse> bilans = semestres.values().stream()
                .sorted(ORDRE_SEMESTRES)
                .map(semestre -> bilanSemestre(semestre, noteParModule))
                .toList();

        return new HistoriqueAcademiqueResponse(
                etudiant.getId(),
                etudiant.getPrenom() + " " + etudiant.getNom(),
                etudiant.getCne(),
                libelle(etudiant.getFiliere()),
                etudiant.getActif(),
                bilans
        );
    }

    private SemestreHistoriqueResponse bilanSemestre(Semestre semestre, Map<Long, Note> noteParModule) {
        List<Module> modules = moduleRepository.findBySemestreId(semestre.getId()).stream()
                .sorted(Comparator.comparing(Module::getCode))
                .toList();

        List<NoteHistoriqueResponse> lignes = new ArrayList<>();
        List<MoyenneCoefficient> moyennes = new ArrayList<>();
        for (Module module : modules) {
            Note note = noteParModule.get(module.getId());
            Double moyenne = moyenneModule(note);
            if (moyenne != null) {
                moyennes.add(new MoyenneCoefficient(moyenne, module.getCoefficient()));
            }
            lignes.add(new NoteHistoriqueResponse(
                    module.getId(),
                    module.getCode(),
                    module.getIntitule(),
                    module.getCoefficient(),
                    module.getCredits(),
                    note == null ? null : note.getNoteCC(),
                    note == null ? null : note.getNoteExamen(),
                    moyenne,
                    statutModule(note, moyenne)
            ));
        }

        // Pas de moyenne ni de decision tant qu'un module du semestre n'est pas note.
        boolean complet = !modules.isEmpty() && moyennes.size() == modules.size();
        Double moyenneSemestre = complet ? regleDeliberation.moyennePonderee(moyennes) : null;

        return new SemestreHistoriqueResponse(
                semestre.getId(),
                semestre.getCode(),
                semestre.getAnneeUniversitaire(),
                libelle(semestre.getFiliere()),
                complet,
                moyenneSemestre,
                regleDeliberation.statut(moyenneSemestre),
                lignes
        );
    }

    private Double moyenneModule(Note note) {
        if (note == null) {
            return null;
        }
        if (note.getMoyenneModule() != null) {
            return note.getMoyenneModule();
        }
        return regleDeliberation.moyenneModule(note.getNoteCC(), note.getNoteExamen());
    }

    private StatutDeliberation statutModule(Note note, Double moyenne) {
        if (note != null && note.getStatutDeliberation() != null) {
            return note.getStatutDeliberation();
        }
        return regleDeliberation.statut(moyenne);
    }

    private static String libelle(Filiere filiere) {
        return filiere == null ? null : filiere.getCode() + " - " + filiere.getIntitule();
    }

    private static int numeroSemestre(Semestre semestre) {
        Matcher matcher = NUMERO_SEMESTRE.matcher(semestre.getCode());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : Integer.MAX_VALUE;
    }
}
