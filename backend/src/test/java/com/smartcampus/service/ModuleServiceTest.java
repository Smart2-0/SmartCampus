package com.smartcampus.service;

import com.smartcampus.dto.ModuleRequest;
import com.smartcampus.dto.ModuleResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModuleServiceTest {

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private SeanceRepository seanceRepository;

    @InjectMocks
    private ModuleService moduleService;

    @Test
    void findAllSupportsAllFilterCombinations() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Module mod = module(100L, "INF-401", "Microservices", 2.0, 4, s7);

        when(moduleRepository.findAll()).thenReturn(List.of(mod));
        when(moduleRepository.findBySemestreId(10L)).thenReturn(List.of(mod));
        when(moduleRepository.findBySemestreFiliereId(1L)).thenReturn(List.of(mod));
        when(moduleRepository.findBySemestreIdAndSemestreFiliereId(10L, 1L)).thenReturn(List.of(mod));

        assertThat(moduleService.findAll(null, null)).hasSize(1);
        verify(moduleRepository).findAll();

        assertThat(moduleService.findAll(10L, null)).hasSize(1);
        verify(moduleRepository).findBySemestreId(10L);

        assertThat(moduleService.findAll(null, 1L)).hasSize(1);
        verify(moduleRepository).findBySemestreFiliereId(1L);

        List<ModuleResponse> both = moduleService.findAll(10L, 1L);
        assertThat(both).hasSize(1);
        assertThat(both.get(0).filiereCode()).isEqualTo("ILSI");
        assertThat(both.get(0).semestreCode()).isEqualTo("S7");
        verify(moduleRepository).findBySemestreIdAndSemestreFiliereId(10L, 1L);
    }

    @Test
    void findByIdReturnsModuleOrThrowsNotFound() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Module mod = module(100L, "INF-401", "Microservices", 2.0, 4, s7);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(mod));
        when(moduleRepository.findById(999L)).thenReturn(Optional.empty());

        ModuleResponse response = moduleService.findById(100L);
        assertThat(response.code()).isEqualTo("INF-401");
        assertThat(response.coefficient()).isEqualTo(2.0);
        assertThat(response.credits()).isEqualTo(4);

        assertThatThrownBy(() -> moduleService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createValidatesUniquenessAndParentSemestre() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        when(moduleRepository.existsByCodeIgnoreCase("INF-401")).thenReturn(false);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(moduleRepository.save(any(Module.class))).thenAnswer(inv -> {
            Module saved = inv.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        ModuleResponse created = moduleService.create(new ModuleRequest(" inf-401 ", " Microservices ", 2.0, 4, 10L, null));
        assertThat(created.id()).isEqualTo(100L);
        assertThat(created.code()).isEqualTo("INF-401");
        assertThat(created.intitule()).isEqualTo("Microservices");

        when(moduleRepository.existsByCodeIgnoreCase("INF-401")).thenReturn(true);
        assertThatThrownBy(() -> moduleService.create(new ModuleRequest("inf-401", "Dup", 1.0, 2, 10L, null)))
                .isInstanceOf(ConflictException.class);

        when(moduleRepository.existsByCodeIgnoreCase("INF-999")).thenReturn(false);
        when(semestreRepository.findById(88L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> moduleService.create(new ModuleRequest("INF-999", "Orphan", 1.0, 2, 88L, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateAndDeleteHandleConflictAndNotFound() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Module existing = module(100L, "INF-401", "Old", 2.0, 4, s7);

        when(moduleRepository.findById(100L)).thenReturn(Optional.of(existing));
        when(moduleRepository.existsByCodeIgnoreCaseAndIdNot("INF-501", 100L)).thenReturn(false);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(moduleRepository.save(existing)).thenReturn(existing);

        ModuleResponse updated = moduleService.update(100L, new ModuleRequest("inf-501", "Updated", 3.0, 5, 10L, null));
        assertThat(updated.code()).isEqualTo("INF-501");
        assertThat(updated.credits()).isEqualTo(5);

        when(moduleRepository.existsByCodeIgnoreCaseAndIdNot("INF-402", 100L)).thenReturn(true);
        assertThatThrownBy(() -> moduleService.update(100L, new ModuleRequest("INF-402", "Dup", 1.0, 2, 10L, null)))
                .isInstanceOf(ConflictException.class);

        moduleService.delete(100L);
        verify(moduleRepository).delete(existing);

        when(moduleRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> moduleService.delete(999L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(moduleRepository, never()).deleteById(999L);
    }

    @Test
    void deleteIsRefusedWhileTheModuleIsScheduled() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Module planned = module(100L, "INF-401", "Microservices", 2.0, 4, s7);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(planned));
        when(seanceRepository.existsByModule_Id(100L)).thenReturn(true);

        assertThatThrownBy(() -> moduleService.delete(100L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("emploi du temps");
        verify(moduleRepository, never()).delete(any(Module.class));
    }

    @Test
    void deleteIsRefusedWhenGradesExistForTheModule() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Module graded = module(100L, "INF-401", "Microservices", 2.0, 4, s7);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(graded));
        when(noteRepository.existsByModule_Id(100L)).thenReturn(true);

        assertThatThrownBy(() -> moduleService.delete(100L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("notes");
        verify(moduleRepository, never()).delete(any(Module.class));
    }

    @Test
    void createAndUpdateAssignAnActiveTeacherOrClearTheAssignment() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        Enseignant enseignant = enseignant(50L, "Karim", "Benali", true);
        when(moduleRepository.existsByCodeIgnoreCase("INF-410")).thenReturn(false);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(enseignantRepository.findById(50L)).thenReturn(Optional.of(enseignant));
        when(moduleRepository.save(any(Module.class))).thenAnswer(inv -> {
            Module saved = inv.getArgument(0);
            saved.setId(110L);
            return saved;
        });

        ModuleResponse created = moduleService.create(new ModuleRequest("INF-410", "Cloud", 2.0, 4, 10L, 50L));
        assertThat(created.enseignantId()).isEqualTo(50L);
        assertThat(created.enseignantNomComplet()).isEqualTo("Karim Benali");

        Module existing = module(110L, "INF-410", "Cloud", 2.0, 4, s7);
        existing.setEnseignant(enseignant);
        when(moduleRepository.findById(110L)).thenReturn(Optional.of(existing));
        when(moduleRepository.existsByCodeIgnoreCaseAndIdNot("INF-410", 110L)).thenReturn(false);

        ModuleResponse cleared = moduleService.update(110L, new ModuleRequest("INF-410", "Cloud", 2.0, 4, 10L, null));
        assertThat(cleared.enseignantId()).isNull();
        assertThat(cleared.enseignantNomComplet()).isNull();
        assertThat(existing.getEnseignant()).isNull();
    }

    @Test
    void assignmentIsRefusedForAnUnknownOrInactiveTeacher() {
        Filiere ilsi = filiere(1L, "ILSI");
        Semestre s7 = semestre(10L, "S7", ilsi);
        when(moduleRepository.existsByCodeIgnoreCase("INF-410")).thenReturn(false);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(enseignantRepository.findById(404L)).thenReturn(Optional.empty());
        when(enseignantRepository.findById(51L)).thenReturn(Optional.of(enseignant(51L, "Nadia", "Alaoui", false)));

        assertThatThrownBy(() -> moduleService.create(new ModuleRequest("INF-410", "Cloud", 2.0, 4, 10L, 404L)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> moduleService.create(new ModuleRequest("INF-410", "Cloud", 2.0, 4, 10L, 51L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("desactive");
        verify(moduleRepository, never()).save(any(Module.class));
    }

    private Enseignant enseignant(Long id, String prenom, String nom, boolean actif) {
        Enseignant e = new Enseignant(nom, prenom, prenom.toLowerCase() + "@smartcampus.ma", "hash",
                "ENS-" + id, "Informatique", "Professeur");
        e.setId(id);
        e.setActif(actif);
        return e;
    }

    private Filiere filiere(Long id, String code) {
        Filiere f = new Filiere(code, "Intitule " + code, null);
        f.setId(id);
        return f;
    }

    private Semestre semestre(Long id, String code, Filiere filiere) {
        Semestre s = new Semestre(code, "2026-2027", filiere);
        s.setId(id);
        return s;
    }

    private Module module(Long id, String code, String intitule, Double coef, Integer credits, Semestre semestre) {
        Module m = new Module(code, intitule, coef, credits, semestre);
        m.setId(id);
        return m;
    }
}
