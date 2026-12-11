package com.smartcampus.service;

import com.smartcampus.dto.EmploiDuTempsResponse;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.SeanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Consultation de l'emploi du temps hebdomadaire par l'enseignant ou l'etudiant connecte (SMAR-15 / US-10).
 * Les droits (Admin ou proprietaire du profil) sont verifies par le controleur.
 */
@Service
@Transactional(readOnly = true)
public class EmploiDuTempsService {

    private static final Pattern NUMERO_SEMESTRE = Pattern.compile("(\\d{1,9})");
    /** Du plus recent au plus ancien : annee universitaire, puis numero de semestre decroissants. */
    static final Comparator<Semestre> PLUS_RECENT_D_ABORD = Comparator
            .comparing(Semestre::getAnneeUniversitaire)
            .thenComparingInt(EmploiDuTempsService::numero)
            .thenComparing(Semestre::getCode)
            .reversed();

    private final SeanceRepository seanceRepository;
    private final EnseignantRepository enseignantRepository;
    private final EtudiantRepository etudiantRepository;

    public EmploiDuTempsService(SeanceRepository seanceRepository,
                                EnseignantRepository enseignantRepository,
                                EtudiantRepository etudiantRepository) {
        this.seanceRepository = seanceRepository;
        this.enseignantRepository = enseignantRepository;
        this.etudiantRepository = etudiantRepository;
    }

    /**
     * Seances des modules affectes a l'enseignant. Sans {@code semestreId}, tous ses semestres
     * planifies sont affiches ; chaque seance indique son semestre.
     */
    public EmploiDuTempsResponse emploiEnseignant(Long enseignantId, Long semestreId) {
        if (!enseignantRepository.existsById(enseignantId)) {
            throw new ResourceNotFoundException("Enseignant introuvable avec l'id : " + enseignantId);
        }
        List<Seance> seances = seanceRepository.findByEnseignantId(enseignantId);
        Map<Long, Semestre> semestres = new LinkedHashMap<>();
        seances.forEach(seance -> semestres.putIfAbsent(seance.getModule().getSemestre().getId(),
                seance.getModule().getSemestre()));
        if (semestreId != null && !semestres.containsKey(semestreId)) {
            throw new ResourceNotFoundException("Aucune séance de cet enseignant n'est planifiée dans ce semestre");
        }
        List<SeanceResponse> affichees = seances.stream()
                .filter(seance -> semestreId == null || seance.getModule().getSemestre().getId().equals(semestreId))
                .sorted(PlanificationService.ORDRE_SEANCES)
                .map(PlanificationService::toResponse)
                .toList();
        return new EmploiDuTempsResponse(options(semestres.values().stream().toList()), semestreId, affichees);
    }

    /**
     * Seances du semestre demande, parmi ceux de la filiere actuelle de l'etudiant. Sans
     * {@code semestreId}, le semestre planifie le plus recent de sa filiere est affiche.
     */
    public EmploiDuTempsResponse emploiEtudiant(Long etudiantId, Long semestreId) {
        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable avec l'id : " + etudiantId));
        if (etudiant.getFiliere() == null) {
            return new EmploiDuTempsResponse(List.of(), null, List.of());
        }
        List<Semestre> planifies = seanceRepository.findSemestresPlanifiesDeFiliere(etudiant.getFiliere().getId())
                .stream()
                .sorted(PLUS_RECENT_D_ABORD)
                .toList();
        if (planifies.isEmpty()) {
            return new EmploiDuTempsResponse(List.of(), null, List.of());
        }
        Long affiche = semestreId != null ? semestreId : planifies.get(0).getId();
        if (planifies.stream().noneMatch(semestre -> semestre.getId().equals(affiche))) {
            throw new ResourceNotFoundException("Ce semestre n'est pas planifié pour la filière de l'étudiant");
        }
        List<SeanceResponse> seances = seanceRepository.findBySemestreId(affiche).stream()
                .sorted(PlanificationService.ORDRE_SEANCES)
                .map(PlanificationService::toResponse)
                .toList();
        return new EmploiDuTempsResponse(options(planifies), affiche, seances);
    }

    private static List<SemestreOptionResponse> options(List<Semestre> semestres) {
        return semestres.stream()
                .sorted(PLUS_RECENT_D_ABORD)
                .map(semestre -> new SemestreOptionResponse(semestre.getId(), semestre.getCode(),
                        semestre.getAnneeUniversitaire(), semestre.getFiliere().getCode()))
                .toList();
    }

    private static int numero(Semestre semestre) {
        Matcher matcher = NUMERO_SEMESTRE.matcher(semestre.getCode());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }
}
