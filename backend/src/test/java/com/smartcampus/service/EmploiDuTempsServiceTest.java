package com.smartcampus.service;

import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmploiDuTempsServiceTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private EtudiantRepository etudiantRepository;
    @Mock private SeanceRepository seanceRepository;
    @Mock private SemestreRepository semestreRepository;

    @InjectMocks private EmploiDuTempsService service;

    @Test
    void teacherCanViewOnlyTheirOwnTimetable() {
        Utilisateur teacher = user(Role.ENSEIGNANT, true);
        teacher.setId(12L);
        when(utilisateurRepository.findByEmail("prof@smartcampus.ma")).thenReturn(Optional.of(teacher));

        assertThat(service.isTeacherOwner(12L, " PROF@SmartCampus.ma ")).isTrue();
        assertThat(service.isTeacherOwner(13L, "prof@smartcampus.ma")).isFalse();
    }

    @Test
    void inactiveOrWrongRoleUserCannotOwnTeacherSchedule() {
        Utilisateur inactiveTeacher = user(Role.ENSEIGNANT, false);
        inactiveTeacher.setId(12L);
        when(utilisateurRepository.findByEmail("prof@smartcampus.ma")).thenReturn(Optional.of(inactiveTeacher));

        assertThat(service.isTeacherOwner(12L, "prof@smartcampus.ma")).isFalse();

        Utilisateur student = user(Role.ETUDIANT, true);
        student.setId(12L);
        when(utilisateurRepository.findByEmail("etudiant@smartcampus.ma")).thenReturn(Optional.of(student));
        assertThat(service.isTeacherOwner(12L, "etudiant@smartcampus.ma")).isFalse();
    }

    @Test
    void studentCanViewOnlyTheirOwnActiveSchedule() {
        Etudiant student = student(true);
        student.setId(21L);
        Etudiant inactiveStudent = student(false);
        inactiveStudent.setId(22L);
        when(etudiantRepository.findById(21L)).thenReturn(Optional.of(student));
        when(etudiantRepository.findById(22L)).thenReturn(Optional.of(inactiveStudent));

        assertThat(service.isStudentOwner(21L, " ETUDIANT@SmartCampus.ma ")).isTrue();
        assertThat(service.isStudentOwner(21L, "autre@smartcampus.ma")).isFalse();
        assertThat(service.isStudentOwner(22L, "etudiant@smartcampus.ma")).isFalse();
    }

    @Test
    void studentWithoutFiliereHasNoSemesterTimetable() {
        Etudiant student = student(true);
        student.setId(21L);
        when(etudiantRepository.findById(21L)).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> service.studentTimetable(21L, 4L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404 NOT_FOUND");
    }

    @Test
    void studentCannotReadSemesterFromAnotherFiliere() {
        Filiere assignedFiliere = mock(Filiere.class);
        when(assignedFiliere.getId()).thenReturn(7L);
        Etudiant student = mock(Etudiant.class);
        when(student.getActif()).thenReturn(true);
        when(student.getFiliere()).thenReturn(assignedFiliere);
        when(etudiantRepository.findById(21L)).thenReturn(Optional.of(student));

        Filiere otherFiliere = mock(Filiere.class);
        when(otherFiliere.getId()).thenReturn(8L);
        Semestre otherSemester = mock(Semestre.class);
        when(otherSemester.getFiliere()).thenReturn(otherFiliere);
        when(semestreRepository.findById(4L)).thenReturn(Optional.of(otherSemester));

        assertThatThrownBy(() -> service.studentTimetable(21L, 4L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404 NOT_FOUND");
    }

    @Test
    void studentScheduleUsesOnlyTheirFiliereAndSelectedSemester() {
        Filiere assignedFiliere = mock(Filiere.class);
        when(assignedFiliere.getId()).thenReturn(7L);
        Etudiant student = mock(Etudiant.class);
        when(student.getActif()).thenReturn(true);
        when(student.getFiliere()).thenReturn(assignedFiliere);
        when(etudiantRepository.findById(21L)).thenReturn(Optional.of(student));

        Semestre semester = mock(Semestre.class);
        when(semester.getId()).thenReturn(4L);
        when(semester.getFiliere()).thenReturn(assignedFiliere);
        when(semestreRepository.findById(4L)).thenReturn(Optional.of(semester));
        when(seanceRepository.findStudentSessions(7L, 4L)).thenReturn(List.of());

        assertThat(service.studentTimetable(21L, 4L)).isEmpty();
    }

    private Utilisateur user(Role role, boolean active) {
        return new Utilisateur("Test", "User", "user@smartcampus.ma", "hash", role, active);
    }

    private Etudiant student(boolean active) {
        Etudiant student = new Etudiant("Test", "Student", "etudiant@smartcampus.ma", "hash",
                "CNE-TEST-1", java.time.LocalDate.of(2003, 5, 14), "INSCRIT", null);
        student.setActif(active);
        return student;
    }
}
