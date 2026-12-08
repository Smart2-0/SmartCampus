package com.smartcampus.service;

import com.smartcampus.dto.NoteRequest;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NoteServiceTest {
    private static final String TEACHER_EMAIL = "prof@smartcampus.ma";
    private static final String STUDENT_EMAIL = "etudiant@smartcampus.ma";

    @Mock private NoteRepository noteRepository;
    @Mock private EtudiantRepository etudiantRepository;
    @Mock private ModuleRepository moduleRepository;
    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private SeanceRepository seanceRepository;
    @Mock private SemestreRepository semestreRepository;
    @InjectMocks private NoteService service;

    private Utilisateur teacher;
    private Etudiant student;
    private Module module;
    private Seance assignment;

    @BeforeEach
    void setUp() {
        teacher = new Utilisateur("Test", "Prof", TEACHER_EMAIL, "hash", Role.ENSEIGNANT, true);
        teacher.setId(10L);
        student = mock(Etudiant.class);
        when(student.getId()).thenReturn(20L);
        when(student.getNom()).thenReturn("Étudiante");
        when(student.getPrenom()).thenReturn("Salma");
        when(student.getEmail()).thenReturn(STUDENT_EMAIL);
        when(student.getActif()).thenReturn(true);
        Filiere studentFiliere = filiere(7L);
        when(student.getFiliere()).thenReturn(studentFiliere);
        module = module(30L, 1.0);
        assignment = mock(Seance.class);
        when(assignment.getModule()).thenReturn(module);
    }

    @Test
    void moduleAverageUsesConfirmedFortySixtyRatioAndRoundsToTwoDecimals() {
        assertThat(service.calculerMoyenneModule(10.0, 15.0)).isEqualTo(13.0);
        assertThat(service.calculerMoyenneModule(10.0, null)).isNull();
        assertThat(service.calculerMoyenneModule(null, 15.0)).isNull();
    }

    @Test
    void statusThresholdsAreInclusiveAtTwelveAndEight() {
        assertThat(service.calculerStatut(12.0)).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(service.calculerStatut(11.99)).isEqualTo(StatutDeliberation.RATTRAPAGE);
        assertThat(service.calculerStatut(8.0)).isEqualTo(StatutDeliberation.RATTRAPAGE);
        assertThat(service.calculerStatut(7.99)).isEqualTo(StatutDeliberation.AJOURNE);
        assertThat(service.calculerStatut(null)).isNull();
    }

    @Test
    void createValidGradeUpsertsAndCalculatesItsStatus() {
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(moduleRepository.findById(30L)).thenReturn(Optional.of(module));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment));
        when(noteRepository.findByEtudiant_IdAndModule_Id(20L, 30L)).thenReturn(Optional.empty());
        when(noteRepository.save(any(Note.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.saveNote(new NoteRequest(20L, 30L, 10.0, 15.0), TEACHER_EMAIL);

        assertThat(result.created()).isTrue();
        assertThat(result.note().moyenneModule()).isEqualTo(13.0);
        assertThat(result.note().statutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
        verify(noteRepository).save(any(Note.class));
    }

    @Test
    void adminGetsModuleOptionsAndModuleNotes() {
        Utilisateur admin = new Utilisateur("Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true);
        admin.setId(1L);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(moduleRepository.findAllByOrderByCodeAsc()).thenReturn(List.of(module));
        when(moduleRepository.findById(30L)).thenReturn(Optional.of(module));
        when(noteRepository.findAllByModuleId(30L)).thenReturn(List.of());

        var modules = service.modulesForCurrentUser("admin@smartcampus.ma");
        var notes = service.notesByModule(30L, "admin@smartcampus.ma");

        assertThat(modules).hasSize(1);
        assertThat(modules.get(0).filiereIntitule()).isEqualTo("ILSI");
        assertThat(notes).isEmpty();
    }

    @Test
    void teacherSeesOnlyDistinctModulesAssignedThroughTheirSessions() {
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment, assignment));

        var modules = service.modulesForCurrentUser(TEACHER_EMAIL);

        assertThat(modules).hasSize(1);
        assertThat(modules.get(0).id()).isEqualTo(30L);
    }

    @Test
    void duplicateStudentModuleUpdatesExistingNoteInsteadOfCreatingAnother() {
        Note existing = mock(Note.class);
        when(existing.getId()).thenReturn(99L);
        when(existing.getEtudiant()).thenReturn(student);
        when(existing.getModule()).thenReturn(module);
        when(existing.getNoteCC()).thenReturn(10.0);
        when(existing.getNoteExamen()).thenReturn(15.0);
        when(existing.getMoyenneModule()).thenReturn(13.0);
        when(existing.getStatutDeliberation()).thenReturn(StatutDeliberation.ADMIS);
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(moduleRepository.findById(30L)).thenReturn(Optional.of(module));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment));
        when(noteRepository.findByEtudiant_IdAndModule_Id(20L, 30L)).thenReturn(Optional.of(existing));
        when(noteRepository.save(existing)).thenReturn(existing);

        var result = service.saveNote(new NoteRequest(20L, 30L, 11.0, 14.0), TEACHER_EMAIL);

        assertThat(result.created()).isFalse();
        verify(existing).setNoteCC(11.0);
        verify(existing).setNoteExamen(14.0);
        verify(existing).setSaisiePar(teacher);
    }

    @Test
    void updateNoteRecalculatesValuesForAssignedTeacher() {
        Note existing = mock(Note.class);
        when(existing.getId()).thenReturn(99L);
        when(existing.getEtudiant()).thenReturn(student);
        when(existing.getModule()).thenReturn(module);
        when(existing.getNoteCC()).thenReturn(10.0);
        when(existing.getNoteExamen()).thenReturn(15.0);
        when(existing.getMoyenneModule()).thenReturn(13.0);
        when(existing.getStatutDeliberation()).thenReturn(StatutDeliberation.ADMIS);
        when(noteRepository.findById(99L)).thenReturn(Optional.of(existing));
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment));
        when(noteRepository.save(existing)).thenReturn(existing);

        var result = service.updateNote(99L, new NoteRequest(20L, 30L, 8.0, 10.0), TEACHER_EMAIL);

        assertThat(result.moyenneModule()).isEqualTo(13.0);
        verify(existing).setNoteCC(8.0);
        verify(existing).setNoteExamen(10.0);
        verify(existing).setSaisiePar(teacher);
    }

    @Test
    void updateNoteCannotChangeTheStudentOrModule() {
        Note existing = mock(Note.class);
        when(existing.getEtudiant()).thenReturn(student);
        when(existing.getModule()).thenReturn(module);
        when(noteRepository.findById(99L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.updateNote(99L, new NoteRequest(21L, 30L, 10.0, 10.0), TEACHER_EMAIL))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400 BAD_REQUEST");
    }

    @Test
    void teacherCannotSaveGradesForUnassignedModule() {
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(moduleRepository.findById(30L)).thenReturn(Optional.of(module));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of());

        assertThatThrownBy(() -> service.saveNote(new NoteRequest(20L, 30L, 10.0, 10.0), TEACHER_EMAIL))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403 FORBIDDEN");
        verify(noteRepository, never()).save(any(Note.class));
    }

    @Test
    void rejectsScoresOutsideZeroToTwentyEvenWhenCalledDirectly() {
        assertThatThrownBy(() -> service.calculerMoyenneModule(-0.01, 10.0))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400 BAD_REQUEST");
        assertThatThrownBy(() -> service.calculerMoyenneModule(10.0, 20.01))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400 BAD_REQUEST");
    }

    @Test
    void rejectsStudentFromDifferentFiliere() {
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(moduleRepository.findById(30L)).thenReturn(Optional.of(module));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment));
        Filiere otherFiliere = filiere(8L);
        when(student.getFiliere()).thenReturn(otherFiliere);

        assertThatThrownBy(() -> service.saveNote(new NoteRequest(20L, 30L, 10.0, 10.0), TEACHER_EMAIL))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400 BAD_REQUEST");
        verify(noteRepository, never()).save(any(Note.class));
    }

    @Test
    void semesterAverageWeightsCompleteModuleGradesAndIgnoresPartialGrades() {
        Utilisateur admin = new Utilisateur("Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true);
        admin.setId(1L);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        Semestre currentSemester = semester(40L);
        when(semestreRepository.findById(40L)).thenReturn(Optional.of(currentSemester));
        Note first = note(10.0, 2.0, 101L);
        Note second = note(16.0, 1.0, 102L);
        Note partial = note(null, 5.0, 103L);
        when(noteRepository.findAllByEtudiantIdAndSemestreId(20L, 40L)).thenReturn(List.of(first, second, partial));

        var result = service.semesterAverage(20L, 40L, "admin@smartcampus.ma");

        assertThat(result.moyenneSemestre()).isEqualTo(12.0);
        assertThat(result.statutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(result.modules()).hasSize(3);
    }

    @Test
    void semesterAverageIsNullWhenNoModuleHasACompleteGrade() {
        Utilisateur admin = new Utilisateur("Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true);
        admin.setId(1L);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        Semestre currentSemester = semester(40L);
        Note partial = note(null, 10.0, 101L);
        when(semestreRepository.findById(40L)).thenReturn(Optional.of(currentSemester));
        when(noteRepository.findAllByEtudiantIdAndSemestreId(20L, 40L)).thenReturn(List.of(partial));

        var result = service.semesterAverage(20L, 40L, "admin@smartcampus.ma");

        assertThat(result.moyenneSemestre()).isNull();
        assertThat(result.statutDeliberation()).isNull();
    }

    @Test
    void studentCanOnlyReadTheirOwnNotes() {
        Utilisateur otherStudentUser = new Utilisateur("Other", "Student", STUDENT_EMAIL, "hash", Role.ETUDIANT, true);
        otherStudentUser.setId(20L);
        Etudiant another = mock(Etudiant.class);
        when(another.getId()).thenReturn(21L);
        when(another.getEmail()).thenReturn("another@smartcampus.ma");
        when(another.getActif()).thenReturn(true);
        when(utilisateurRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(otherStudentUser));
        when(etudiantRepository.findById(21L)).thenReturn(Optional.of(another));

        assertThatThrownBy(() -> service.notesByStudent(21L, STUDENT_EMAIL))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403 FORBIDDEN");
    }

    @Test
    void studentCanReadOwnNotesAndSemesters() {
        Utilisateur studentUser = new Utilisateur("Étudiante", "Salma", STUDENT_EMAIL, "hash", Role.ETUDIANT, true);
        studentUser.setId(20L);
        when(utilisateurRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(studentUser));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(noteRepository.findAllByEtudiantId(20L)).thenReturn(List.of());
        Semestre listedSemester = semester(40L);
        when(semestreRepository.findAll()).thenReturn(List.of(listedSemester));

        assertThat(service.notesByStudent(20L, STUDENT_EMAIL)).isEmpty();
        assertThat(service.semestersForStudent(20L, STUDENT_EMAIL)).extracting("id").containsExactly(40L);
    }

    @Test
    void academicHistoryGroupsExistingGradesBySemesterAndCalculatesWeightedAverage() {
        Utilisateur admin = new Utilisateur("Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true);
        admin.setId(1L);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        when(student.getCne()).thenReturn("CNE20");
        Semestre listedSemester = semester(40L);
        when(semestreRepository.findAll()).thenReturn(List.of(listedSemester));
        Note existingGrade = note(13.0, 2.0, 30L);
        when(noteRepository.findAllByEtudiantId(20L)).thenReturn(List.of(existingGrade));

        var history = service.academicHistory(20L, "admin@smartcampus.ma");

        assertThat(history.cne()).isEqualTo("CNE20");
        assertThat(history.semestres()).hasSize(1);
        assertThat(history.semestres().get(0).moyenne()).isEqualTo(13.0);
        assertThat(history.semestres().get(0).notes()).hasSize(1);
    }

    @Test
    void academicHistoryRetainsSemestersFromGradesInAPreviousFiliere() {
        Utilisateur admin = new Utilisateur("Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true);
        admin.setId(1L);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(admin));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        Semestre currentSemester = semester(40L);
        when(semestreRepository.findAll()).thenReturn(List.of(currentSemester));

        Semestre oldSemester = semester(39L, filiere(8L));
        Module oldModule = module(39L, 1.0);
        when(oldModule.getSemestre()).thenReturn(oldSemester);
        Note oldGrade = mock(Note.class);
        when(oldGrade.getEtudiant()).thenReturn(student);
        when(oldGrade.getModule()).thenReturn(oldModule);
        when(oldGrade.getMoyenneModule()).thenReturn(14.0);
        when(oldGrade.getNoteCC()).thenReturn(13.0);
        when(oldGrade.getNoteExamen()).thenReturn(14.0);
        when(oldGrade.getStatutDeliberation()).thenReturn(StatutDeliberation.ADMIS);
        when(noteRepository.findAllByEtudiantId(20L)).thenReturn(List.of(oldGrade));

        var history = service.academicHistory(20L, "admin@smartcampus.ma");

        assertThat(history.semestres()).hasSize(2);
        assertThat(history.semestres()).extracting("filiereCode").contains("GL");
    }

    @Test
    void teacherCanReadStudentNotesOnlyForTheirAssignedModules() {
        when(utilisateurRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        Note assignedNote = note(13.0, 1.0, 30L);
        when(noteRepository.findAllByEtudiantId(20L)).thenReturn(List.of(assignedNote));
        when(seanceRepository.findTeacherSessions(10L, null)).thenReturn(List.of(assignment));

        assertThat(service.notesByStudent(20L, TEACHER_EMAIL)).hasSize(1);
    }

    @Test
    void studentSemesterAverageRequiresSelfAccessAndReturnsWeightedSummary() {
        Utilisateur studentUser = new Utilisateur("Étudiante", "Salma", STUDENT_EMAIL, "hash", Role.ETUDIANT, true);
        studentUser.setId(20L);
        when(utilisateurRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(studentUser));
        when(etudiantRepository.findById(20L)).thenReturn(Optional.of(student));
        Semestre currentSemester = semester(40L);
        Note assignedNote = note(13.0, 2.0, 30L);
        when(semestreRepository.findById(40L)).thenReturn(Optional.of(currentSemester));
        when(noteRepository.findAllByEtudiantIdAndSemestreId(20L, 40L)).thenReturn(List.of(assignedNote));

        var result = service.semesterAverage(20L, 40L, STUDENT_EMAIL);

        assertThat(result.moyenneSemestre()).isEqualTo(13.0);
        assertThat(result.statutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
    }

    private Module module(Long id, double coefficient) {
        Filiere filiere = filiere(7L);
        Module result = mock(Module.class);
        when(result.getId()).thenReturn(id);
        when(result.getCode()).thenReturn("MATH-1");
        when(result.getIntitule()).thenReturn("Mathématiques");
        when(result.getCoefficient()).thenReturn(coefficient);
        when(result.getCredits()).thenReturn(4);
        Semestre moduleSemester = semester(40L, filiere);
        when(result.getSemestre()).thenReturn(moduleSemester);
        return result;
    }

    private Note note(Double average, double coefficient, Long moduleId) {
        Note result = mock(Note.class);
        Module noteModule = module(moduleId, coefficient);
        when(result.getEtudiant()).thenReturn(student);
        when(result.getModule()).thenReturn(noteModule);
        when(result.getNoteCC()).thenReturn(average);
        when(result.getNoteExamen()).thenReturn(average);
        when(result.getMoyenneModule()).thenReturn(average);
        when(result.getStatutDeliberation()).thenReturn(average == null ? null : service.calculerStatut(average));
        return result;
    }

    private Semestre semester(Long id) { return semester(id, filiere(7L)); }

    private Semestre semester(Long id, Filiere filiere) {
        Semestre result = mock(Semestre.class);
        when(result.getId()).thenReturn(id);
        when(result.getCode()).thenReturn("S1");
        when(result.getAnneeUniversitaire()).thenReturn("2026-2027");
        when(result.getFiliere()).thenReturn(filiere);
        return result;
    }

    private Filiere filiere(Long id) {
        Filiere result = mock(Filiere.class);
        when(result.getId()).thenReturn(id);
        when(result.getIntitule()).thenReturn("ILSI");
        when(result.getCode()).thenReturn(id == 7L ? "ILSI" : "GL");
        return result;
    }
}
