package com.smartcampus.service;

import com.smartcampus.dto.EmploiDuTempsResponse;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.TypeSeance;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.SeanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmploiDuTempsServiceTest {

    @Mock
    private SeanceRepository seanceRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @InjectMocks
    private EmploiDuTempsService service;

    private Filiere ilsi;
    private Semestre s7;
    private Semestre s9;
    private Enseignant karim;

    @BeforeEach
    void setUp() {
        ilsi = new Filiere("ILSI", "Ingenierie Logicielle", null);
        ilsi.setId(1L);
        s7 = semestre(10L, "S7");
        s9 = semestre(11L, "S9");
        karim = new Enseignant("Benali", "Karim", "karim@smartcampus.ma", "hash", "ENS-1", "Info", "Professeur");
        karim.setId(50L);
    }

    @Test
    void teacherSeesAllPlannedSemestersMostRecentFirstAndCanFilterOne() {
        Seance mardiS7 = seance(1L, JourSemaine.MARDI, module(100L, "INF-401", s7));
        Seance lundiS9 = seance(2L, JourSemaine.LUNDI, module(101L, "INF-901", s9));
        when(enseignantRepository.existsById(50L)).thenReturn(true);
        when(seanceRepository.findByEnseignantId(50L)).thenReturn(List.of(mardiS7, lundiS9));

        EmploiDuTempsResponse tous = service.emploiEnseignant(50L, null);
        assertThat(tous.semestres()).extracting(SemestreOptionResponse::code).containsExactly("S9", "S7");
        assertThat(tous.semestreId()).isNull();
        assertThat(tous.seances()).extracting(SeanceResponse::moduleCode).containsExactly("INF-901", "INF-401");

        EmploiDuTempsResponse s7Seul = service.emploiEnseignant(50L, 10L);
        assertThat(s7Seul.semestreId()).isEqualTo(10L);
        assertThat(s7Seul.seances()).extracting(SeanceResponse::moduleCode).containsExactly("INF-401");

        assertThatThrownBy(() -> service.emploiEnseignant(50L, 99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void unknownTeacherIsNotFound() {
        when(enseignantRepository.existsById(404L)).thenReturn(false);
        assertThatThrownBy(() -> service.emploiEnseignant(404L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void studentSeesTheMostRecentPlannedSemesterOfTheirFiliereByDefault() {
        Etudiant youssef = etudiant(3L, ilsi);
        Seance seanceS9 = seance(2L, JourSemaine.LUNDI, module(101L, "INF-901", s9));
        Seance seanceS7 = seance(1L, JourSemaine.MARDI, module(100L, "INF-401", s7));
        when(etudiantRepository.findById(3L)).thenReturn(Optional.of(youssef));
        when(seanceRepository.findSemestresPlanifiesDeFiliere(1L)).thenReturn(List.of(s7, s9));
        when(seanceRepository.findBySemestreId(11L)).thenReturn(List.of(seanceS9));
        when(seanceRepository.findBySemestreId(10L)).thenReturn(List.of(seanceS7));

        EmploiDuTempsResponse parDefaut = service.emploiEtudiant(3L, null);
        assertThat(parDefaut.semestreId()).isEqualTo(11L);
        assertThat(parDefaut.semestres()).extracting(SemestreOptionResponse::code).containsExactly("S9", "S7");
        assertThat(parDefaut.seances()).extracting(SeanceResponse::moduleCode).containsExactly("INF-901");

        assertThat(service.emploiEtudiant(3L, 10L).seances())
                .extracting(SeanceResponse::moduleCode).containsExactly("INF-401");
        assertThatThrownBy(() -> service.emploiEtudiant(3L, 77L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void studentWithoutFiliereOrPlanningGetsAnEmptyTimetable() {
        when(etudiantRepository.findById(4L)).thenReturn(Optional.of(etudiant(4L, null)));
        assertThat(service.emploiEtudiant(4L, null).seances()).isEmpty();

        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(etudiant(5L, ilsi)));
        when(seanceRepository.findSemestresPlanifiesDeFiliere(1L)).thenReturn(List.of());
        EmploiDuTempsResponse vide = service.emploiEtudiant(5L, null);
        assertThat(vide.semestres()).isEmpty();
        assertThat(vide.semestreId()).isNull();

        when(etudiantRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.emploiEtudiant(404L, null)).isInstanceOf(ResourceNotFoundException.class);
    }

    private Semestre semestre(Long id, String code) {
        Semestre semestre = new Semestre(code, "2026-2027", ilsi);
        semestre.setId(id);
        return semestre;
    }

    private Module module(Long id, String code, Semestre semestre) {
        Module module = new Module(code, "Intitule " + code, 2.0, 4, semestre);
        module.setId(id);
        module.setEnseignant(karim);
        return module;
    }

    private Seance seance(Long id, JourSemaine jour, Module module) {
        Seance seance = new Seance(jour, LocalTime.of(8, 30), LocalTime.of(10, 30), "A101", TypeSeance.COURS, module);
        seance.setId(id);
        return seance;
    }

    private Etudiant etudiant(Long id, Filiere filiere) {
        Etudiant etudiant = new Etudiant("Nom" + id, "Prenom" + id, "etu" + id + "@smartcampus.ma", "hash",
                "CNE" + id, LocalDate.of(2003, 1, 1), "INSCRIT", filiere);
        etudiant.setId(id);
        return etudiant;
    }
}
