package com.smartcampus.service;

import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.service.RegleDeliberation.MoyenneCoefficient;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegleDeliberationTest {

    private final RegleDeliberation regle = new RegleDeliberation(0.40, 0.60);

    @Test
    void moduleAverageWeightsContinuousAssessmentAndExamAndRoundsToTwoDecimals() {
        assertThat(regle.moyenneModule(14.0, 15.5)).isEqualTo(14.9);
        assertThat(regle.moyenneModule(13.33, 12.0)).isEqualTo(12.53);
        assertThat(regle.moyenneModule(0.0, 20.0)).isEqualTo(12.0);
    }

    @Test
    void moduleAverageIsUnknownWhileAGradeIsMissing() {
        assertThat(regle.moyenneModule(null, 15.0)).isNull();
        assertThat(regle.moyenneModule(15.0, null)).isNull();
    }

    @Test
    void statusUsesValidatedThresholds() {
        assertThat(regle.statut(12.0)).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(regle.statut(11.99)).isEqualTo(StatutDeliberation.RATTRAPAGE);
        assertThat(regle.statut(8.0)).isEqualTo(StatutDeliberation.RATTRAPAGE);
        assertThat(regle.statut(7.99)).isEqualTo(StatutDeliberation.AJOURNE);
        assertThat(regle.statut(null)).isNull();
    }

    @Test
    void weightedAverageUsesCoefficients() {
        Double moyenne = regle.moyennePonderee(List.of(
                new MoyenneCoefficient(14.9, 2.0),
                new MoyenneCoefficient(12.2, 2.0),
                new MoyenneCoefficient(9.0, 1.0)
        ));
        assertThat(moyenne).isEqualTo(12.64);
        assertThat(regle.moyennePonderee(List.of())).isNull();
    }

    @Test
    void invalidWeightingIsRejectedAtStartup() {
        assertThatThrownBy(() -> new RegleDeliberation(0.5, 0.6)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new RegleDeliberation(-0.2, 1.2)).isInstanceOf(IllegalStateException.class);
    }
}
