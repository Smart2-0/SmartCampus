package com.smartcampus.service;

import com.smartcampus.entity.StatutDeliberation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Regles de calcul des moyennes et des statuts de deliberation validees par le PO :
 * moyenne de module = CC x 40 % + Examen x 60 % (ponderation configurable),
 * ADMIS a partir de 12, RATTRAPAGE a partir de 8, AJOURNE en dessous.
 * Partagee par l'historique academique (SMAR-10) et le calcul des moyennes (SMAR-17).
 */
@Component
public class RegleDeliberation {

    static final BigDecimal SEUIL_ADMISSION = BigDecimal.valueOf(12);
    static final BigDecimal SEUIL_RATTRAPAGE = BigDecimal.valueOf(8);
    private static final BigDecimal TOLERANCE = new BigDecimal("0.000001");

    private final BigDecimal poidsCC;
    private final BigDecimal poidsExamen;

    public RegleDeliberation(
            @Value("${smartcampus.grades.cc-weight:0.40}") double poidsCC,
            @Value("${smartcampus.grades.exam-weight:0.60}") double poidsExamen
    ) {
        this.poidsCC = BigDecimal.valueOf(poidsCC);
        this.poidsExamen = BigDecimal.valueOf(poidsExamen);
        boolean horsBornes = this.poidsCC.signum() < 0 || this.poidsExamen.signum() < 0;
        boolean sommeInvalide = this.poidsCC.add(this.poidsExamen).subtract(BigDecimal.ONE).abs()
                .compareTo(TOLERANCE) > 0;
        if (horsBornes || sommeInvalide) {
            throw new IllegalStateException(
                    "Ponderation des notes invalide : les poids CC et examen doivent etre positifs et sommer a 1");
        }
    }

    /**
     * @return la moyenne du module arrondie a 2 decimales, ou null tant qu'une des deux notes manque.
     */
    public Double moyenneModule(Double noteCC, Double noteExamen) {
        if (noteCC == null || noteExamen == null) {
            return null;
        }
        BigDecimal moyenne = BigDecimal.valueOf(noteCC).multiply(poidsCC)
                .add(BigDecimal.valueOf(noteExamen).multiply(poidsExamen));
        return arrondir(moyenne);
    }

    /**
     * @return la moyenne ponderee par les coefficients, ou null si aucun coefficient positif n'est fourni.
     */
    public Double moyennePonderee(List<MoyenneCoefficient> elements) {
        BigDecimal somme = BigDecimal.ZERO;
        BigDecimal totalCoefficients = BigDecimal.ZERO;
        for (MoyenneCoefficient element : elements) {
            BigDecimal coefficient = BigDecimal.valueOf(element.coefficient());
            somme = somme.add(BigDecimal.valueOf(element.moyenne()).multiply(coefficient));
            totalCoefficients = totalCoefficients.add(coefficient);
        }
        if (totalCoefficients.signum() <= 0) {
            return null;
        }
        return arrondir(somme.divide(totalCoefficients, 8, RoundingMode.HALF_UP));
    }

    public StatutDeliberation statut(Double moyenne) {
        if (moyenne == null) {
            return null;
        }
        BigDecimal valeur = BigDecimal.valueOf(moyenne);
        if (valeur.compareTo(SEUIL_ADMISSION) >= 0) {
            return StatutDeliberation.ADMIS;
        }
        if (valeur.compareTo(SEUIL_RATTRAPAGE) >= 0) {
            return StatutDeliberation.RATTRAPAGE;
        }
        return StatutDeliberation.AJOURNE;
    }

    private Double arrondir(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public record MoyenneCoefficient(double moyenne, double coefficient) {
    }
}
