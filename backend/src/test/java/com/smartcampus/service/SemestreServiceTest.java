package com.smartcampus.service;

import com.smartcampus.dto.SemestreRequest;
import com.smartcampus.dto.SemestreResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Semestre;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SemestreRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemestreServiceTest {

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @InjectMocks
    private SemestreService semestreService;

    @Test
    void findAllSupportsOptionalFiliereFilter() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        Semestre s7 = semestre(10L, "S7", "2026-2027", ilsi);
        Semestre s8 = semestre(11L, "S8", "2026-2027", ilsi);

        when(semestreRepository.findAll()).thenReturn(List.of(s7, s8));
        when(semestreRepository.findByFiliereId(1L)).thenReturn(List.of(s7));

        List<SemestreResponse> all = semestreService.findAll(null);
        assertThat(all).hasSize(2);
        verify(semestreRepository).findAll();

        List<SemestreResponse> filtered = semestreService.findAll(1L);
        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).code()).isEqualTo("S7");
        assertThat(filtered.get(0).filiereCode()).isEqualTo("ILSI");
        verify(semestreRepository).findByFiliereId(1L);
    }

    @Test
    void findByIdReturnsSemestreOrThrowsNotFound() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        Semestre s7 = semestre(10L, "S7", "2026-2027", ilsi);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(semestreRepository.findById(99L)).thenReturn(Optional.empty());

        SemestreResponse response = semestreService.findById(10L);
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.filiereIntitule()).isEqualTo("Ingenierie Logicielle");

        assertThatThrownBy(() -> semestreService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createValidatesParentFiliereAndUniqueness() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(ilsi));
        when(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereId("S7", "2026-2027", 1L))
                .thenReturn(false);
        when(semestreRepository.save(any(Semestre.class))).thenAnswer(inv -> {
            Semestre saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        SemestreResponse created = semestreService.create(new SemestreRequest(" s7 ", " 2026-2027 ", 1L));
        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.code()).isEqualTo("S7");
        assertThat(created.anneeUniversitaire()).isEqualTo("2026-2027");
        assertThat(created.filiereId()).isEqualTo(1L);

        when(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereId("S7", "2026-2027", 1L))
                .thenReturn(true);
        assertThatThrownBy(() -> semestreService.create(new SemestreRequest("s7", "2026-2027", 1L)))
                .isInstanceOf(ConflictException.class);

        when(filiereRepository.findById(88L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> semestreService.create(new SemestreRequest("S7", "2026-2027", 88L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRejectsAnAcademicYearThatIsNotTwoConsecutiveYears() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(ilsi));

        assertThatThrownBy(() -> semestreService.create(new SemestreRequest("S7", "2026-2028", 1L)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("consecutives");
        assertThatThrownBy(() -> semestreService.create(new SemestreRequest("S7", "2027-2026", 1L)))
                .isInstanceOf(ResponseStatusException.class);
        verify(semestreRepository, never()).save(any());
    }

    @Test
    void updateValidatesExistenceAndUniqueness() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        Semestre existing = semestre(10L, "S7", "2026-2027", ilsi);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(ilsi));
        when(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereIdAndIdNot(
                "S8", "2026-2027", 1L, 10L)).thenReturn(false);
        when(semestreRepository.save(existing)).thenReturn(existing);

        SemestreResponse updated = semestreService.update(10L, new SemestreRequest("s8", "2026-2027", 1L));
        assertThat(updated.code()).isEqualTo("S8");

        when(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereIdAndIdNot(
                "S9", "2026-2027", 1L, 10L)).thenReturn(true);
        assertThatThrownBy(() -> semestreService.update(10L, new SemestreRequest("S9", "2026-2027", 1L)))
                .isInstanceOf(ConflictException.class);

        when(semestreRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> semestreService.update(99L, new SemestreRequest("S8", "2026-2027", 1L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteSuccessOrThrowsConflictWhenModulesExist() {
        Filiere ilsi = filiere(1L, "ILSI", "Ingenierie Logicielle");
        Semestre s7 = semestre(10L, "S7", "2026-2027", ilsi);
        when(semestreRepository.findById(10L)).thenReturn(Optional.of(s7));
        when(moduleRepository.existsBySemestreId(10L)).thenReturn(true);

        assertThatThrownBy(() -> semestreService.delete(10L))
                .isInstanceOf(ConflictException.class);
        verify(semestreRepository, never()).delete(any());

        when(moduleRepository.existsBySemestreId(10L)).thenReturn(false);
        semestreService.delete(10L);
        verify(semestreRepository).delete(s7);

        when(semestreRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> semestreService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Filiere filiere(Long id, String code, String intitule) {
        Filiere f = new Filiere(code, intitule, null);
        f.setId(id);
        return f;
    }

    private Semestre semestre(Long id, String code, String annee, Filiere filiere) {
        Semestre s = new Semestre(code, annee, filiere);
        s.setId(id);
        return s;
    }
}
