package com.smartcampus.service;

import com.smartcampus.dto.DeliberationResponse;
import com.smartcampus.dto.ModuleDeliberationResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.ResultatDeliberationResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliberationServiceTest {

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private NoteRepository noteRepository;

    private final RegleDeliberation regle = new RegleDeliberation(0.40, 0.60);
    private DeliberationService service;
    private Filiere ilsi;
    private Semestre s7;
    private Module inf401;
    private Module inf402;
    private final List<Note> notes = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new DeliberationService(semestreRepository, moduleRepository, etudiantRepository, noteRepository, regle);
        ilsi = new Filiere("ILSI", "Ingenierie Logicielle", null);
        ilsi.setId(1L);
        s7 = new Semestre("S7", "2026-2027", ilsi);
        s7.setId(10L);
        inf401 = module(100L, "INF-401", 2.0);
        inf402 = module(101L, "INF-402", 1.0);
        lenient().when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        // Ordre volontairement inverse : la deliberation trie les modules par code.
        lenient().when(moduleRepository.findBySemestreId(10L)).thenReturn(List.of(inf402, inf401));
        lenient().when(noteRepository.findAllBySemestreId(10L)).thenReturn(notes);
    }

    @Test
    void weightedAveragesDecisionsRanksAndSummary() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef");
        Etudiant salma = etudiant(31L, "Amrani", "Salma");
        Etudiant omar = etudiant(32L, "Tazi", "Omar");
        Etudiant nadia = etudiant(33L, "Alaoui", "Nadia");
        when(etudiantRepository.findByFiliereIdAndActifTrue(1L)).thenReturn(List.of(youssef, salma, omar, nadia));
        // Youssef : INF-401 14.9 (coef 2), INF-402 12.2 (coef 1) -> (29.8 + 12.2) / 3 = 14.0 -> ADMIS
        note(youssef, inf401, 14.0, 15.5);
        note(youssef, inf402, 11.0, 13.0);
        // Salma : 10 et 4 -> (20 + 4) / 3 = 8.0 -> RATTRAPAGE (bien que INF-402 soit ajourne)
        note(salma, inf401, 10.0, 10.0);
        note(salma, inf402, 4.0, 4.0);
        // Omar : 14 et 14 -> 14.0 -> ADMIS, ex aequo avec Youssef
        note(omar, inf401, 14.0, 14.0);
        note(omar, inf402, 14.0, 14.0);
        // Nadia : examen manquant -> semestre incomplet, sans decision ni rang
        note(nadia, inf401, 16.0, 16.0);
        note(nadia, inf402, 15.0, null);

        DeliberationResponse deliberation = service.deliberation(10L);

        assertThat(deliberation.totalCoefficients()).isEqualTo(3.0);
        assertThat(deliberation.resultats()).extracting(ResultatDeliberationResponse::nomComplet)
                .containsExactly("Nadia Alaoui", "Salma Amrani", "Youssef El Idrissi", "Omar Tazi");
        assertThat(deliberation.resultats()).extracting(ResultatDeliberationResponse::moyenneSemestre)
                .containsExactly(null, 8.0, 14.0, 14.0);
        assertThat(deliberation.resultats()).extracting(ResultatDeliberationResponse::statutDeliberation)
                .containsExactly(null, StatutDeliberation.RATTRAPAGE, StatutDeliberation.ADMIS, StatutDeliberation.ADMIS);
        assertThat(deliberation.resultats()).extracting(ResultatDeliberationResponse::rang)
                .containsExactly(null, 3, 1, 1);
        ResultatDeliberationResponse nadiaResultat = deliberation.resultats().get(0);
        assertThat(nadiaResultat.complet()).isFalse();
        assertThat(nadiaResultat.modulesNotes()).isEqualTo(1);
        assertThat(nadiaResultat.notes()).extracting(NoteHistoriqueResponse::moduleCode).containsExactly("INF-401", "INF-402");

        var synthese = deliberation.synthese();
        assertThat(synthese.effectif()).isEqualTo(4);
        assertThat(synthese.complets()).isEqualTo(3);
        assertThat(synthese.incomplets()).isEqualTo(1);
        assertThat(synthese.admis()).isEqualTo(2);
        assertThat(synthese.rattrapage()).isEqualTo(1);
        assertThat(synthese.ajournes()).isZero();
        assertThat(synthese.tauxReussite()).isEqualTo(66.7);
        assertThat(synthese.moyenneGenerale()).isEqualTo(12.0);
        assertThat(synthese.meilleureMoyenne()).isEqualTo(14.0);
        assertThat(synthese.plusBasseMoyenne()).isEqualTo(8.0);

        ModuleDeliberationResponse statsInf401 = deliberation.modules().get(0);
        assertThat(statsInf401.code()).isEqualTo("INF-401");
        assertThat(statsInf401.notesCompletes()).isEqualTo(4);
        // (14.9 + 10 + 14 + 16) / 4 = 13.725 -> 13.73
        assertThat(statsInf401.moyenneClasse()).isEqualTo(13.73);
        assertThat(statsInf401.admis()).isEqualTo(3);
        assertThat(deliberation.modules().get(1).notesCompletes()).isEqualTo(3);
    }

    @Test
    void studentsWhoLeftTheFiliereButHaveNotesAreStillDeliberated() {
        Etudiant parti = etudiant(40L, "Berrada", "Ali");
        parti.setActif(false);
        when(etudiantRepository.findByFiliereIdAndActifTrue(1L)).thenReturn(List.of());
        note(parti, inf401, 6.0, 6.0);
        note(parti, inf402, 6.0, 6.0);

        DeliberationResponse deliberation = service.deliberation(10L);

        assertThat(deliberation.resultats()).singleElement().satisfies(resultat -> {
            assertThat(resultat.actif()).isFalse();
            assertThat(resultat.statutDeliberation()).isEqualTo(StatutDeliberation.AJOURNE);
        });
        assertThat(deliberation.synthese().tauxReussite()).isEqualTo(0.0);
    }

    @Test
    void anEmptySemesterHasNoRateNorAverage() {
        when(etudiantRepository.findByFiliereIdAndActifTrue(1L)).thenReturn(List.of(etudiant(30L, "El Idrissi", "Youssef")));

        DeliberationResponse deliberation = service.deliberation(10L);

        assertThat(deliberation.synthese().complets()).isZero();
        assertThat(deliberation.synthese().tauxReussite()).isNull();
        assertThat(deliberation.synthese().moyenneGenerale()).isNull();
        assertThat(deliberation.modules()).extracting(ModuleDeliberationResponse::moyenneClasse).containsOnlyNulls();
    }

    @Test
    void unknownSemesterIsNotFound() {
        when(semestreRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deliberation(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void percentagesAreRoundedToOneDecimal() {
        assertThat(DeliberationService.pourcentage(1, 3)).isEqualTo(33.3);
        assertThat(DeliberationService.pourcentage(2, 3)).isEqualTo(66.7);
        assertThat(DeliberationService.pourcentage(0, 0)).isNull();
    }

    private void note(Etudiant etudiant, Module module, Double cc, Double examen) {
        Note note = new Note(etudiant, module, cc, examen, null);
        Double moyenne = regle.moyenneModule(cc, examen);
        note.setMoyenneModule(moyenne);
        note.setStatutDeliberation(regle.statut(moyenne));
        notes.add(note);
    }

    private Module module(Long id, String code, double coefficient) {
        Module module = new Module(code, code, coefficient, 4, s7);
        module.setId(id);
        return module;
    }

    private Etudiant etudiant(Long id, String nom, String prenom) {
        Etudiant etudiant = new Etudiant(nom, prenom, prenom.toLowerCase() + "@smartcampus.ma", "hash", "CNE-" + id,
                null, "INSCRIT", ilsi);
        etudiant.setId(id);
        return etudiant;
    }
}
