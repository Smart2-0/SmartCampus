package com.smartcampus.service;

import com.smartcampus.dto.DeliberationResponse;
import com.smartcampus.dto.ModuleDeliberationResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.ResultatDeliberationResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.dto.SyntheseDeliberationResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.service.RegleDeliberation.MoyenneCoefficient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Calcul des moyennes et deliberation d'un semestre (SMAR-17 / US-12).
 * Les moyennes et decisions viennent du meme calcul que l'historique academique ({@link CalculBilanSemestre}) :
 * moyenne de module = CC x 40 % + examen x 60 %, moyenne de semestre ponderee par les coefficients,
 * ADMIS a partir de 12, RATTRAPAGE a partir de 8, AJOURNE en dessous ; pas de decision tant qu'un module manque.
 */
@Service
@Transactional(readOnly = true)
public class DeliberationService {

    private final SemestreRepository semestreRepository;
    private final ModuleRepository moduleRepository;
    private final EtudiantRepository etudiantRepository;
    private final NoteRepository noteRepository;
    private final RegleDeliberation regleDeliberation;
    private final CalculBilanSemestre calculBilanSemestre;

    public DeliberationService(SemestreRepository semestreRepository,
                               ModuleRepository moduleRepository,
                               EtudiantRepository etudiantRepository,
                               NoteRepository noteRepository,
                               RegleDeliberation regleDeliberation) {
        this.semestreRepository = semestreRepository;
        this.moduleRepository = moduleRepository;
        this.etudiantRepository = etudiantRepository;
        this.noteRepository = noteRepository;
        this.regleDeliberation = regleDeliberation;
        this.calculBilanSemestre = new CalculBilanSemestre(regleDeliberation);
    }

    public DeliberationResponse deliberation(Long semestreId) {
        Semestre semestre = semestreRepository.findById(semestreId)
                .orElseThrow(() -> new ResourceNotFoundException("Semestre introuvable"));
        List<Module> modules = moduleRepository.findBySemestreId(semestreId).stream()
                .sorted(Comparator.comparing(Module::getCode))
                .toList();

        Map<Long, Map<Long, Note>> notesParEtudiant = new HashMap<>();
        Map<Long, Etudiant> etudiants = new LinkedHashMap<>();
        etudiantRepository.findByFiliereIdAndActifTrue(semestre.getFiliere().getId())
                .forEach(etudiant -> etudiants.put(etudiant.getId(), etudiant));
        for (Note note : noteRepository.findAllBySemestreId(semestreId)) {
            Etudiant etudiant = note.getEtudiant();
            etudiants.putIfAbsent(etudiant.getId(), etudiant);
            notesParEtudiant.computeIfAbsent(etudiant.getId(), id -> new HashMap<>())
                    .put(note.getModule().getId(), note);
        }

        List<ResultatDeliberationResponse> resultats = etudiants.values().stream()
                .sorted(NoteService.ORDRE_ETUDIANTS)
                .map(etudiant -> resultat(etudiant, calculBilanSemestre.bilan(semestre, modules,
                        notesParEtudiant.getOrDefault(etudiant.getId(), Map.of()))))
                .toList();
        resultats = avecRangs(resultats);

        double totalCoefficients = modules.stream().mapToDouble(Module::getCoefficient).sum();
        return new DeliberationResponse(
                semestre.getId(),
                semestre.getCode(),
                semestre.getAnneeUniversitaire(),
                CalculBilanSemestre.libelle(semestre.getFiliere()),
                totalCoefficients,
                synthese(resultats),
                statistiquesModules(modules, resultats),
                resultats
        );
    }

    private static ResultatDeliberationResponse resultat(Etudiant etudiant, SemestreHistoriqueResponse bilan) {
        int modulesNotes = (int) bilan.notes().stream().filter(ligne -> ligne.moyenneModule() != null).count();
        return new ResultatDeliberationResponse(
                etudiant.getId(),
                etudiant.getCne(),
                etudiant.getPrenom() + " " + etudiant.getNom(),
                Boolean.TRUE.equals(etudiant.getActif()),
                bilan.complet(),
                modulesNotes,
                bilan.moyenneSemestre(),
                bilan.statutDeliberation(),
                null,
                bilan.notes()
        );
    }

    /** Rang parmi les semestres complets, par moyenne decroissante ; les ex aequo partagent le meme rang. */
    static List<ResultatDeliberationResponse> avecRangs(List<ResultatDeliberationResponse> resultats) {
        List<Double> moyennes = resultats.stream()
                .map(ResultatDeliberationResponse::moyenneSemestre)
                .filter(Objects::nonNull)
                .toList();
        return resultats.stream().map(resultat -> {
            if (resultat.moyenneSemestre() == null) {
                return resultat;
            }
            int rang = 1 + (int) moyennes.stream().filter(moyenne -> moyenne > resultat.moyenneSemestre()).count();
            return new ResultatDeliberationResponse(resultat.etudiantId(), resultat.cne(), resultat.nomComplet(),
                    resultat.actif(), resultat.complet(), resultat.modulesNotes(), resultat.moyenneSemestre(),
                    resultat.statutDeliberation(), rang, resultat.notes());
        }).toList();
    }

    private SyntheseDeliberationResponse synthese(List<ResultatDeliberationResponse> resultats) {
        List<Double> moyennes = resultats.stream()
                .map(ResultatDeliberationResponse::moyenneSemestre)
                .filter(Objects::nonNull)
                .toList();
        int admis = compter(resultats, StatutDeliberation.ADMIS);
        int complets = moyennes.size();
        return new SyntheseDeliberationResponse(
                resultats.size(),
                complets,
                resultats.size() - complets,
                admis,
                compter(resultats, StatutDeliberation.RATTRAPAGE),
                compter(resultats, StatutDeliberation.AJOURNE),
                pourcentage(admis, complets),
                moyenneSimple(moyennes),
                moyennes.stream().max(Double::compare).orElse(null),
                moyennes.stream().min(Double::compare).orElse(null)
        );
    }

    private List<ModuleDeliberationResponse> statistiquesModules(List<Module> modules,
                                                                 List<ResultatDeliberationResponse> resultats) {
        List<ModuleDeliberationResponse> statistiques = new ArrayList<>();
        for (int index = 0; index < modules.size(); index++) {
            Module module = modules.get(index);
            int position = index;
            List<Double> moyennes = resultats.stream()
                    .map(resultat -> resultat.notes().get(position))
                    .map(NoteHistoriqueResponse::moyenneModule)
                    .filter(Objects::nonNull)
                    .toList();
            int admis = (int) moyennes.stream()
                    .filter(moyenne -> regleDeliberation.statut(moyenne) == StatutDeliberation.ADMIS)
                    .count();
            statistiques.add(new ModuleDeliberationResponse(module.getId(), module.getCode(), module.getIntitule(),
                    module.getCoefficient(), module.getCredits(), moyennes.size(), moyenneSimple(moyennes), admis));
        }
        return statistiques;
    }

    private Double moyenneSimple(List<Double> valeurs) {
        if (valeurs.isEmpty()) {
            return null;
        }
        return regleDeliberation.moyennePonderee(valeurs.stream().map(valeur -> new MoyenneCoefficient(valeur, 1)).toList());
    }

    private static int compter(List<ResultatDeliberationResponse> resultats, StatutDeliberation statut) {
        return (int) resultats.stream().filter(resultat -> resultat.statutDeliberation() == statut).count();
    }

    static Double pourcentage(int nombre, int total) {
        if (total == 0) {
            return null;
        }
        return BigDecimal.valueOf(nombre * 100L)
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
