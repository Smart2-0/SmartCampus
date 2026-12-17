package com.smartcampus.service;

import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.service.RegleDeliberation.MoyenneCoefficient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Bilan d'un etudiant sur un semestre, partage par l'historique academique (SMAR-10), la deliberation (SMAR-17)
 * et le releve PDF (SMAR-18) : une ligne par module, moyenne ponderee par les coefficients et decision
 * seulement quand tous les modules du semestre ont une moyenne.
 */
public class CalculBilanSemestre {

    private final RegleDeliberation regleDeliberation;

    public CalculBilanSemestre(RegleDeliberation regleDeliberation) {
        this.regleDeliberation = regleDeliberation;
    }

    /**
     * @param modules       modules du semestre (tries par code dans le bilan)
     * @param noteParModule notes de l'etudiant, indexees par identifiant de module
     */
    public SemestreHistoriqueResponse bilan(Semestre semestre, List<Module> modules, Map<Long, Note> noteParModule) {
        List<Module> modulesTries = modules.stream().sorted(Comparator.comparing(Module::getCode)).toList();
        List<NoteHistoriqueResponse> lignes = new ArrayList<>();
        List<MoyenneCoefficient> moyennes = new ArrayList<>();
        for (Module module : modulesTries) {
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
        boolean complet = !modulesTries.isEmpty() && moyennes.size() == modulesTries.size();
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

    static String libelle(Filiere filiere) {
        return filiere == null ? null : filiere.getCode() + " - " + filiere.getIntitule();
    }
}
