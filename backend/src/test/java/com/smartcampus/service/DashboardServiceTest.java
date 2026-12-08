package com.smartcampus.service;

import com.smartcampus.dto.FiliereDashboardStat;
import com.smartcampus.dto.GradeOverview;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.DashboardDataRepository;
import com.smartcampus.repository.DashboardEtudiantRepository;
import com.smartcampus.repository.DashboardModuleRepository;
import com.smartcampus.repository.DashboardUtilisateurRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock private UtilisateurRepository utilisateurs;
    @Mock private DashboardEtudiantRepository etudiants;
    @Mock private DashboardUtilisateurRepository comptes;
    @Mock private FiliereRepository filieres;
    @Mock private DashboardModuleRepository modules;
    @Mock private SemestreRepository semestres;
    @Mock private SeanceRepository seances;
    @Mock private DashboardDataRepository donnees;
    @Mock private NoteService noteService;
    @InjectMocks private DashboardService service;

    @Test
    void adminGetsGlobalCountsAndSuccessRateOverDeliberatedNotes() {
        Utilisateur admin = user(1L, "admin@smartcampus.ma", Role.ADMIN);
        when(utilisateurs.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(etudiants.countByActifTrue()).thenReturn(24L);
        when(comptes.countByRoleAndActifTrue(Role.ENSEIGNANT)).thenReturn(5L);
        when(filieres.count()).thenReturn(3L);
        when(donnees.globalGradeOverview()).thenReturn(new GradeOverview(10L, 7L, 13.5));
        when(donnees.statsParFiliere()).thenReturn(List.of(
                new FiliereDashboardStat(1L, "ILSI", "Informatique", 24L, 13.5, 70.0)));

        var result = service.getStats("admin@smartcampus.ma");

        assertThat(result.role()).isEqualTo("ADMIN");
        assertThat(result.nombreEtudiants()).isEqualTo(24L);
        assertThat(result.nombreEnseignants()).isEqualTo(5L);
        assertThat(result.tauxReussiteGlobal()).isEqualTo(70.0);
        assertThat(result.statsParFiliere()).hasSize(1);
        assertThat(result.genereLe()).isNotNull();
    }

    @Test
    void teacherStatsUseModulesFromSavedSessionsAndAggregateTheirGrades() {
        Utilisateur teacher = user(7L, "prof@smartcampus.ma", Role.ENSEIGNANT);
        Module module = module(12L, "MATH", "Mathématiques");
        Seance session = mock(Seance.class);
        when(session.getModule()).thenReturn(module);
        when(utilisateurs.findByEmail("prof@smartcampus.ma")).thenReturn(Optional.of(teacher));
        when(seances.findTeacherSessions(7L, null)).thenReturn(List.of(session, session));
        Etudiant teacherStudent = teacherStudent(20L);
        Note grade = note(teacherStudent, module, 14.0, StatutDeliberation.ADMIS);
        when(grade.getEtudiant()).thenReturn(teacherStudent);
        when(donnees.notesCompleteByModules(anyCollection())).thenReturn(List.of(grade));

        var result = service.getStats("prof@smartcampus.ma");

        assertThat(result.role()).isEqualTo("ENSEIGNANT");
        assertThat(result.nombreModulesEnseignes()).isEqualTo(1L);
        assertThat(result.nombreEtudiantsSuivis()).isEqualTo(1L);
        assertThat(result.moyenneModulesEnseignes()).isEqualTo(14.0);
        assertThat(result.tauxReussiteModulesEnseignes()).isEqualTo(100.0);
        assertThat(result.statsParModule()).hasSize(1);
    }

    @Test
    void studentGetsWeightedSemesterAverageAndProgressForLatestSemester() {
        Utilisateur account = user(20L, "etudiant@smartcampus.ma", Role.ETUDIANT);
        Etudiant student = mock(Etudiant.class);
        Filiere filiere = mock(Filiere.class);
        Semestre semester = mock(Semestre.class);
        Semestre olderSemester = mock(Semestre.class);
        Module module = module(12L, "MATH", "Mathématiques");
        when(module.getCoefficient()).thenReturn(2.0);
        Note grade = note(student, module, 14.0, StatutDeliberation.ADMIS);
        when(utilisateurs.findByEmail("etudiant@smartcampus.ma")).thenReturn(Optional.of(account));
        when(etudiants.findByEmailIgnoreCase("etudiant@smartcampus.ma")).thenReturn(Optional.of(student));
        when(student.getId()).thenReturn(20L);
        when(student.getActif()).thenReturn(true);
        when(student.getFiliere()).thenReturn(filiere);
        when(filiere.getId()).thenReturn(4L);
        when(semester.getId()).thenReturn(30L);
        when(semester.getCode()).thenReturn("S2");
        when(semester.getAnneeUniversitaire()).thenReturn("2026-2027");
        when(semester.getFiliere()).thenReturn(filiere);
        when(olderSemester.getAnneeUniversitaire()).thenReturn("2025-2026");
        when(olderSemester.getFiliere()).thenReturn(filiere);
        when(semestres.findAll()).thenReturn(List.of(olderSemester, semester));
        when(modules.findAllBySemestre_IdOrderByCodeAsc(30L)).thenReturn(List.of(module));
        when(donnees.findByEtudiant_IdAndModule_Semestre_IdAndStatutDeliberationIsNotNull(20L, 30L))
                .thenReturn(List.of(grade));
        when(noteService.calculerStatut(14.0)).thenReturn(StatutDeliberation.ADMIS);

        var result = service.getStats("etudiant@smartcampus.ma");

        assertThat(result.role()).isEqualTo("ETUDIANT");
        assertThat(result.semestreCode()).isEqualTo("S2");
        assertThat(result.moyenneSemestreCourant()).isEqualTo(14.0);
        assertThat(result.nombreModulesValides()).isEqualTo(1L);
        assertThat(result.nombreModulesTotal()).isEqualTo(1L);
        assertThat(result.progressionSemestre()).isEqualTo(100.0);
    }

    @Test
    void inactiveOrUnknownAccountIsRejected() {
        Utilisateur inactive = user(9L, "off@smartcampus.ma", Role.ADMIN);
        inactive.setActif(false);
        when(utilisateurs.findByEmail("off@smartcampus.ma")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.getStats("off@smartcampus.ma"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private Utilisateur user(Long id, String email, Role role) {
        Utilisateur user = new Utilisateur("Test", "User", email, "hash", role, true);
        user.setId(id);
        return user;
    }

    private Etudiant teacherStudent(Long id) {
        Etudiant student = mock(Etudiant.class);
        when(student.getId()).thenReturn(id);
        return student;
    }

    private Module module(Long id, String code, String title) {
        Module module = mock(Module.class);
        when(module.getId()).thenReturn(id);
        when(module.getCode()).thenReturn(code);
        when(module.getIntitule()).thenReturn(title);
        return module;
    }

    private Note note(Etudiant student, Module module, double average, StatutDeliberation status) {
        Note grade = mock(Note.class);
        when(grade.getModule()).thenReturn(module);
        when(grade.getMoyenneModule()).thenReturn(average);
        when(grade.getStatutDeliberation()).thenReturn(status);
        return grade;
    }
}
