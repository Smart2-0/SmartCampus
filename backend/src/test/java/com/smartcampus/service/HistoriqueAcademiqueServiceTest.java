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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoriqueAcademiqueServiceTest {

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private NoteRepository noteRepository;

    private HistoriqueAcademiqueService service;

    private Filiere ilsi;
    private Semestre s7;
    private Semestre s8;
    private Module inf401;
    private Module inf402;
    private Module inf403;
    private Module inf404;

    @BeforeEach
    void setUp() {
        service = new HistoriqueAcademiqueService(etudiantRepository, semestreRepository, moduleRepository,
                noteRepository, new RegleDeliberation(0.40, 0.60));
        ilsi = filiere(1L, "ILSI");
        s7 = semestre(10L, "S7", "2026-2027", ilsi);
        s8 = semestre(11L, "S8", "2026-2027", ilsi);
        inf401 = module(100L, "INF-401", 2.0, s7);
        inf402 = module(101L, "INF-402", 2.0, s7);
        inf403 = module(102L, "INF-403", 1.5, s8);
        inf404 = module(103L, "INF-404", 1.5, s8);
        lenient().when(moduleRepository.findBySemestreId(10L)).thenReturn(List.of(inf402, inf401));
        lenient().when(moduleRepository.findBySemestreId(11L)).thenReturn(List.of(inf403, inf404));
    }

    @Test
    void completeSemesterGetsWeightedAverageAndDecision() {
        Etudiant student = student(5L, ilsi, true);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of(s8, s7));
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of(
                note(student, inf401, 14.0, 15.5, 14.9, StatutDeliberation.ADMIS),
                note(student, inf402, 11.0, 13.0, 12.2, StatutDeliberation.ADMIS)
        ));

        HistoriqueAcademiqueResponse historique = service.historique(5L);

        assertThat(historique.nomComplet()).isEqualTo("Youssef El Idrissi");
        assertThat(historique.filiere()).isEqualTo("ILSI - Intitule ILSI");
        assertThat(historique.semestres()).extracting(SemestreHistoriqueResponse::semestreCode)
                .containsExactly("S7", "S8");

        SemestreHistoriqueResponse bilanS7 = historique.semestres().get(0);
        assertThat(bilanS7.complet()).isTrue();
        assertThat(bilanS7.moyenneSemestre()).isEqualTo(13.55);
        assertThat(bilanS7.statutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(bilanS7.notes()).extracting(NoteHistoriqueResponse::moduleCode).containsExactly("INF-401", "INF-402");
    }

    @Test
    void incompleteSemesterHasNoAverageNorDecisionEvenIfGradedModulesArePassed() {
        Etudiant student = student(5L, ilsi, true);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of(s8));
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of(
                note(student, inf403, 16.0, 17.0, null, null)
        ));

        SemestreHistoriqueResponse bilanS8 = service.historique(5L).semestres().get(0);

        assertThat(bilanS8.complet()).isFalse();
        assertThat(bilanS8.moyenneSemestre()).isNull();
        assertThat(bilanS8.statutDeliberation()).isNull();
        // Moyenne du module recalculee quand elle n'est pas stockee ; module non note present sans valeurs.
        assertThat(bilanS8.notes().get(0).moyenneModule()).isEqualTo(16.6);
        assertThat(bilanS8.notes().get(0).statut()).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(bilanS8.notes().get(1).moduleCode()).isEqualTo("INF-404");
        assertThat(bilanS8.notes().get(1).moyenneModule()).isNull();
    }

    @Test
    void semestersFromAPreviousFiliereRemainInTheHistory() {
        Filiere gind = filiere(2L, "GIND");
        Semestre s5gind = semestre(20L, "S5", "2025-2026", gind);
        Module ind301 = module(200L, "IND-301", 1.0, s5gind);
        when(moduleRepository.findBySemestreId(20L)).thenReturn(List.of(ind301));

        Etudiant student = student(5L, ilsi, true);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of(s7));
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of(
                note(student, ind301, 10.0, 12.0, 11.2, StatutDeliberation.RATTRAPAGE)
        ));

        List<SemestreHistoriqueResponse> semestres = service.historique(5L).semestres();

        assertThat(semestres).extracting(SemestreHistoriqueResponse::semestreCode).containsExactly("S5", "S7");
        assertThat(semestres.get(0).filiere()).isEqualTo("GIND - Intitule GIND");
        assertThat(semestres.get(0).statutDeliberation()).isEqualTo(StatutDeliberation.RATTRAPAGE);
    }

    @Test
    void semestersAreSortedNumericallyWithinAYear() {
        Semestre s10 = semestre(12L, "S10", "2026-2027", ilsi);
        Semestre s9 = semestre(13L, "S9", "2026-2027", ilsi);
        when(moduleRepository.findBySemestreId(anyLong())).thenReturn(List.of());
        Etudiant student = student(5L, ilsi, true);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of(s10, s9));
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of());

        assertThat(service.historique(5L).semestres()).extracting(SemestreHistoriqueResponse::semestreCode)
                .containsExactly("S9", "S10");
    }

    @Test
    void deactivatedStudentHistoryIsStillAvailable() {
        Etudiant student = student(5L, ilsi, false);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of());
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of());

        HistoriqueAcademiqueResponse historique = service.historique(5L);

        assertThat(historique.actif()).isFalse();
        assertThat(historique.semestres()).isEmpty();
    }

    @Test
    void studentWithoutFiliereAndGradesHasAnEmptyHistory() {
        Etudiant student = student(5L, null, true);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(noteRepository.findAllByEtudiantId(5L)).thenReturn(List.of());

        HistoriqueAcademiqueResponse historique = service.historique(5L);

        assertThat(historique.filiere()).isNull();
        assertThat(historique.semestres()).isEmpty();
    }

    @Test
    void unknownStudentIsNotFound() {
        when(etudiantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.historique(99L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    private Filiere filiere(Long id, String code) {
        Filiere filiere = new Filiere(code, "Intitule " + code, null);
        filiere.setId(id);
        return filiere;
    }

    private Semestre semestre(Long id, String code, String annee, Filiere filiere) {
        Semestre semestre = new Semestre(code, annee, filiere);
        semestre.setId(id);
        return semestre;
    }

    private Module module(Long id, String code, Double coefficient, Semestre semestre) {
        Module module = new Module(code, "Module " + code, coefficient, 3, semestre);
        module.setId(id);
        return module;
    }

    private Etudiant student(Long id, Filiere filiere, boolean actif) {
        Etudiant student = new Etudiant("El Idrissi", "Youssef", "youssef@smartcampus.ma", "hash",
                "DEMO-001", LocalDate.of(2003, 5, 14), "INSCRIT", filiere);
        student.setId(id);
        student.setActif(actif);
        return student;
    }

    private Note note(Etudiant student, Module module, Double cc, Double exam, Double moyenne,
                      StatutDeliberation statut) {
        Note note = new Note(student, module, cc, exam, null);
        note.setMoyenneModule(moyenne);
        note.setStatutDeliberation(statut);
        return note;
    }
}
