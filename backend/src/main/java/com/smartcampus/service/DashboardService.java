package com.smartcampus.service;

import com.smartcampus.dto.AdminDashboardResponse;
import com.smartcampus.dto.AvancementModuleResponse;
import com.smartcampus.dto.EffectifFiliereResponse;
import com.smartcampus.dto.EnseignantDashboardResponse;
import com.smartcampus.dto.EtudiantDashboardResponse;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.MoyenneModuleResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tableau de bord adapte au profil connecte (SMAR-19 / US-14). Les effectifs, le taux de reussite et les moyennes
 * sont calcules en base (count / avg JPQL) ; le tableau de bord etudiant reprend son historique academique.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final FiliereRepository filiereRepository;
    private final ModuleRepository moduleRepository;
    private final NoteRepository noteRepository;
    private final HistoriqueAcademiqueService historiqueAcademiqueService;
    private final EmploiDuTempsService emploiDuTempsService;

    public DashboardService(UtilisateurRepository utilisateurRepository,
                            EtudiantRepository etudiantRepository,
                            EnseignantRepository enseignantRepository,
                            FiliereRepository filiereRepository,
                            ModuleRepository moduleRepository,
                            NoteRepository noteRepository,
                            HistoriqueAcademiqueService historiqueAcademiqueService,
                            EmploiDuTempsService emploiDuTempsService) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.filiereRepository = filiereRepository;
        this.moduleRepository = moduleRepository;
        this.noteRepository = noteRepository;
        this.historiqueAcademiqueService = historiqueAcademiqueService;
        this.emploiDuTempsService = emploiDuTempsService;
    }

    /** @return {@link AdminDashboardResponse}, {@link EnseignantDashboardResponse} ou {@link EtudiantDashboardResponse} */
    public Object stats(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable"));
        return switch (utilisateur.getRole()) {
            case ADMIN -> admin();
            case ENSEIGNANT -> enseignant(utilisateur.getId());
            case ETUDIANT -> etudiant(utilisateur.getId());
        };
    }

    AdminDashboardResponse admin() {
        long notesCompletes = noteRepository.countByMoyenneModuleIsNotNull();
        long admis = noteRepository.countByStatutDeliberation(StatutDeliberation.ADMIS);
        List<EffectifFiliereResponse> effectifs = new ArrayList<>(etudiantRepository.effectifsParFiliere());
        long sansFiliere = etudiantRepository.countByActifTrueAndFiliereIsNull();
        if (sansFiliere > 0) {
            effectifs.add(new EffectifFiliereResponse("Non affecté", sansFiliere));
        }
        return new AdminDashboardResponse(
                "ADMIN",
                etudiantRepository.countByActifTrue(),
                enseignantRepository.countByActifTrue(),
                filiereRepository.count(),
                moduleRepository.count(),
                notesCompletes,
                DeliberationService.pourcentage((int) admis, (int) notesCompletes),
                arrondir(noteRepository.moyenneGenerale()),
                effectifs
        );
    }

    EnseignantDashboardResponse enseignant(Long enseignantId) {
        List<Module> modules = moduleRepository.findByEnseignantIdOrderByCodeAsc(enseignantId);
        List<AvancementModuleResponse> avancements = new ArrayList<>();
        Set<Long> filieres = new LinkedHashSet<>();
        long notesCompletes = 0;
        long notesAttendues = 0;
        for (Module module : modules) {
            Long filiereId = module.getSemestre().getFiliere().getId();
            filieres.add(filiereId);
            long inscrits = etudiantRepository.countByFiliereIdAndActifTrue(filiereId);
            long completes = noteRepository.countNotesCompletes(module.getId());
            notesCompletes += completes;
            notesAttendues += inscrits;
            avancements.add(new AvancementModuleResponse(module.getId(), module.getCode(), module.getIntitule(),
                    module.getSemestre().getCode(), module.getSemestre().getFiliere().getCode(), inscrits, completes,
                    arrondir(noteRepository.moyenneDuModule(module.getId()))));
        }
        long etudiantsConcernes = filieres.stream().mapToLong(etudiantRepository::countByFiliereIdAndActifTrue).sum();
        return new EnseignantDashboardResponse(
                "ENSEIGNANT",
                modules.size(),
                etudiantsConcernes,
                notesCompletes,
                notesAttendues,
                DeliberationService.pourcentage((int) notesCompletes, (int) notesAttendues),
                arrondir(noteRepository.moyenneDesModulesDe(enseignantId)),
                avancements
        );
    }

    EtudiantDashboardResponse etudiant(Long etudiantId) {
        HistoriqueAcademiqueResponse historique = historiqueAcademiqueService.historique(etudiantId);
        SemestreHistoriqueResponse dernierComplet = null;
        List<MoyenneModuleResponse> moyennes = new ArrayList<>();
        int modulesValides = 0;
        int modulesEnAttente = 0;
        for (SemestreHistoriqueResponse semestre : historique.semestres()) {
            if (semestre.complet()) {
                dernierComplet = semestre;
            }
            for (NoteHistoriqueResponse note : semestre.notes()) {
                if (note.moyenneModule() == null) {
                    modulesEnAttente++;
                    continue;
                }
                if (note.statut() == StatutDeliberation.ADMIS) {
                    modulesValides++;
                }
                moyennes.add(new MoyenneModuleResponse(note.moduleCode(), note.moduleIntitule(),
                        semestre.semestreCode(), note.moyenneModule(), note.statut()));
            }
        }
        int seances = emploiDuTempsService.emploiEtudiant(etudiantId, null).seances().size();
        return new EtudiantDashboardResponse(
                "ETUDIANT",
                historique.filiere(),
                dernierComplet == null ? null : dernierComplet.semestreCode() + " " + dernierComplet.anneeUniversitaire(),
                dernierComplet == null ? null : dernierComplet.moyenneSemestre(),
                dernierComplet == null ? null : dernierComplet.statutDeliberation(),
                moyennes.size(),
                modulesValides,
                modulesEnAttente,
                seances,
                moyennes
        );
    }

    private static Double arrondir(Double valeur) {
        return valeur == null ? null : BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
