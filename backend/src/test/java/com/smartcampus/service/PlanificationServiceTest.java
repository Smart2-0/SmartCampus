package com.smartcampus.service;

import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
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
