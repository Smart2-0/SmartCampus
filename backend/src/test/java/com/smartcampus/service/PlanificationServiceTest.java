package com.smartcampus.service;

import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanificationServiceTest {
    @Mock private ModuleRepository moduleRepository;
    @Mock private SemestreRepository semestreRepository;
    @Mock private SeanceRepository seanceRepository;
    @Mock private UtilisateurRepository userRepository;

    @Test
    void generatesAConflictFreeSessionForAnAssignedModule() {
        Semestre semester = semester();
        Module module = module(semester, teacher());
        when(semestreRepository.findById(2L)).thenReturn(Optional.of(semester));
        when(moduleRepository.findBySemestreIdOrderByCodeAsc(2L)).thenReturn(List.of(module));
        when(seanceRepository.findAll()).thenReturn(List.of());

        var result = service().generate(2L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).jour()).isEqualTo("LUNDI");
        assertThat(result.get(0).heureDebut().toString()).isEqualTo("08:00");
        verify(seanceRepository).saveAll(anyList());
    }

    @Test
    void refusesGenerationWhenModuleHasNoTeacher() {
        Semestre semester = semester();
        Module module = module(semester, null);
        when(semestreRepository.findById(2L)).thenReturn(Optional.of(semester));
        when(moduleRepository.findBySemestreIdOrderByCodeAsc(2L)).thenReturn(List.of(module));
        when(seanceRepository.findAll()).thenReturn(List.of());

        assertThatThrownBy(() -> service().generate(2L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("enseignant actif");
        verify(seanceRepository, never()).saveAll(anyList());
    }

    @Test
    void doesNotDuplicateAnAlreadyScheduledModule() {
        Semestre semester = semester();
        Module module = module(semester, teacher());
        Seance existing = mock(Seance.class);
        when(existing.getModule()).thenReturn(module);
        when(semestreRepository.findById(2L)).thenReturn(Optional.of(semester));
        when(moduleRepository.findBySemestreIdOrderByCodeAsc(2L)).thenReturn(List.of(module));
        when(seanceRepository.findAll()).thenReturn(List.of(existing));

        assertThat(service().generate(2L)).isEmpty();
        verify(seanceRepository, never()).saveAll(anyList());
    }

    @Test
    void manualCreationRejectsRoomTeacherAndFiliereConflicts() {
        assertManualConflict(ConflictType.ROOM);
        assertManualConflict(ConflictType.TEACHER);
        assertManualConflict(ConflictType.FILIERE);
    }

    @Test
    void manualCreationRejectsTeacherNotAssignedToTheModule() {
        Module module = module(semester(), teacher());
        Utilisateur otherTeacher = teacher();
        lenient().when(otherTeacher.getId()).thenReturn(9L);
        when(moduleRepository.findById(3L)).thenReturn(Optional.of(module));
        when(userRepository.findById(9L)).thenReturn(Optional.of(otherTeacher));

        assertThatThrownBy(() -> service().create(request(9L, "08:00", "10:00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("doit être affecté au module");
        verify(seanceRepository, never()).save(org.mockito.ArgumentMatchers.any(Seance.class));
    }

    @Test
    void manualCreationRejectsInvalidTimeRangeBeforeCheckingConflicts() {
        Module module = module(semester(), teacher());
        Utilisateur teacher = teacher();
        when(moduleRepository.findById(3L)).thenReturn(Optional.of(module));
        when(userRepository.findById(8L)).thenReturn(Optional.of(teacher));

        assertThatThrownBy(() -> service().create(request(8L, "10:00", "08:00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("L'heure de début doit précéder l'heure de fin");
        verify(seanceRepository, never()).findAll();
    }

    private void assertManualConflict(ConflictType type) {
        Module assignedModule = module(semester(), teacher());
        long existingTeacherId = type == ConflictType.TEACHER ? 8L : 9L;
        long existingFiliereId = type == ConflictType.FILIERE ? 1L : 2L;
        String existingRoom = type == ConflictType.ROOM ? "A101" : "A102";
        Seance existing = existingSession(existingTeacherId, existingRoom, existingFiliereId);
        Utilisateur assignedTeacher = teacher();
        lenient().when(moduleRepository.findById(3L)).thenReturn(Optional.of(assignedModule));
        lenient().when(userRepository.findById(8L)).thenReturn(Optional.of(assignedTeacher));
        lenient().when(seanceRepository.findAll()).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service().create(request(8L, "08:00", "10:00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Conflit détecté");
        verify(seanceRepository, never()).save(org.mockito.ArgumentMatchers.any(Seance.class));
    }

    private Seance existingSession(long teacherId, String room, long filiereId) {
        Utilisateur existingTeacher = teacher();
        lenient().when(existingTeacher.getId()).thenReturn(teacherId);
        Filiere filiere = mock(Filiere.class);
        lenient().when(filiere.getId()).thenReturn(filiereId);
        Semestre semester = semester();
        lenient().when(semester.getFiliere()).thenReturn(filiere);
        Module module = module(semester, existingTeacher);
        Seance session = mock(Seance.class);
        lenient().when(session.getJour()).thenReturn("LUNDI");
        lenient().when(session.getHeureDebut()).thenReturn(LocalTime.of(8, 0));
        lenient().when(session.getHeureFin()).thenReturn(LocalTime.of(10, 0));
        lenient().when(session.getSalle()).thenReturn(room);
        lenient().when(session.getEnseignant()).thenReturn(existingTeacher);
        lenient().when(session.getModule()).thenReturn(module);
        return session;
    }

    private SeanceRequest request(long teacherId, String start, String end) {
        return new SeanceRequest("LUNDI", LocalTime.parse(start), LocalTime.parse(end), "A101",
                "COURS", 3L, teacherId);
    }

    private enum ConflictType { ROOM, TEACHER, FILIERE }

    private PlanificationService service() {
        return new PlanificationService(moduleRepository, semestreRepository, seanceRepository, userRepository);
    }

    private Semestre semester() {
        Filiere filiere = mock(Filiere.class);
        lenient().when(filiere.getId()).thenReturn(1L);
        Semestre semester = mock(Semestre.class);
        lenient().when(semester.getId()).thenReturn(2L);
        lenient().when(semester.getFiliere()).thenReturn(filiere);
        lenient().when(semester.getCode()).thenReturn("S1");
        return semester;
    }

    private Utilisateur teacher() {
        Utilisateur teacher = mock(Utilisateur.class);
        lenient().when(teacher.getId()).thenReturn(8L);
        lenient().when(teacher.getRole()).thenReturn(Role.ENSEIGNANT);
        lenient().when(teacher.getActif()).thenReturn(true);
        return teacher;
    }

    private Module module(Semestre semester, Utilisateur teacher) {
        Module module = mock(Module.class);
        lenient().when(module.getId()).thenReturn(3L);
        lenient().when(module.getCode()).thenReturn("MAT101");
        lenient().when(module.getIntitule()).thenReturn("Mathématiques");
        lenient().when(module.getSemestre()).thenReturn(semester);
        lenient().when(module.getEnseignant()).thenReturn(teacher);
        return module;
    }
}
