package com.smartcampus.service;

import com.smartcampus.dto.FiliereRequest;
import com.smartcampus.dto.FiliereResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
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
class FiliereServiceTest {

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @InjectMocks
    private FiliereService filiereService;

    @Test
    void findAllReturnsMappedFilieres() {
        Filiere f1 = filiere(1L, "ILSI", "Ingenierie Logicielle", "Desc");
        Filiere f2 = filiere(2L, "GIND", "Genie Industriel", null);
        when(filiereRepository.findAll()).thenReturn(List.of(f1, f2));

        List<FiliereResponse> result = filiereService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).code()).isEqualTo("ILSI");
        assertThat(result.get(1).code()).isEqualTo("GIND");
    }

    @Test
    void findByIdReturnsFiliereOrThrowsNotFound() {
        Filiere f1 = filiere(1L, "ILSI", "Ingenierie Logicielle", "Desc");
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(f1));
        when(filiereRepository.findById(99L)).thenReturn(Optional.empty());

        FiliereResponse response = filiereService.findById(1L);
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.intitule()).isEqualTo("Ingenierie Logicielle");

        assertThatThrownBy(() -> filiereService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createNormalizesFieldsAndSavesFiliere() {
        when(filiereRepository.existsByCodeIgnoreCase("ILSI")).thenReturn(false);
        when(filiereRepository.save(any(Filiere.class))).thenAnswer(inv -> {
            Filiere saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        FiliereResponse response = filiereService.create(new FiliereRequest(" ilsi ", "  Genie Logiciel ", "   "));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.code()).isEqualTo("ILSI");
        assertThat(response.intitule()).isEqualTo("Genie Logiciel");
        assertThat(response.description()).isNull();
    }

    @Test
    void createThrowsConflictWhenCodeAlreadyExists() {
        when(filiereRepository.existsByCodeIgnoreCase("ILSI")).thenReturn(true);

        assertThatThrownBy(() -> filiereService.create(new FiliereRequest("ilsi", "Doublon", null)))
                .isInstanceOf(ConflictException.class);

        verify(filiereRepository, never()).save(any());
    }

    @Test
    void updateSuccessAndValidatesConflictAndNotFound() {
        Filiere existing = filiere(1L, "ILSI", "Old", "Old desc");
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(filiereRepository.existsByCodeIgnoreCaseAndIdNot("ILSI-2", 1L)).thenReturn(false);
        when(filiereRepository.save(existing)).thenReturn(existing);

        FiliereResponse updated = filiereService.update(1L, new FiliereRequest("ilsi-2", "New Title", " New Desc "));
        assertThat(updated.code()).isEqualTo("ILSI-2");
        assertThat(updated.intitule()).isEqualTo("New Title");
        assertThat(updated.description()).isEqualTo("New Desc");

        when(filiereRepository.existsByCodeIgnoreCaseAndIdNot("GIND", 1L)).thenReturn(true);
        assertThatThrownBy(() -> filiereService.update(1L, new FiliereRequest("gind", "Dup", null)))
                .isInstanceOf(ConflictException.class);

        when(filiereRepository.findById(77L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> filiereService.update(77L, new FiliereRequest("X", "X", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteSuccessOrThrowsConflictWhenSemestresExist() {
        Filiere existing = filiere(1L, "ILSI", "Ingenierie", null);
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(semestreRepository.existsByFiliereId(1L)).thenReturn(true);

        assertThatThrownBy(() -> filiereService.delete(1L))
                .isInstanceOf(ConflictException.class);
        verify(filiereRepository, never()).delete(any());

        when(semestreRepository.existsByFiliereId(1L)).thenReturn(false);
        filiereService.delete(1L);
        verify(filiereRepository).delete(existing);
    }

    @Test
    void deleteIsRefusedWhileStudentsAreEnrolledInTheFiliere() {
        Filiere existing = filiere(1L, "ILSI", "Ingenierie", null);
        when(filiereRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(semestreRepository.existsByFiliereId(1L)).thenReturn(false);
        when(etudiantRepository.existsByFiliereId(1L)).thenReturn(true);

        assertThatThrownBy(() -> filiereService.delete(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("etudiants");
        verify(filiereRepository, never()).delete(any());
    }

    @Test
    void deleteThrowsNotFoundWhenFiliereMissing() {
        when(filiereRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> filiereService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Filiere filiere(Long id, String code, String intitule, String description) {
        Filiere f = new Filiere(code, intitule, description);
        f.setId(id);
        return f;
    }
}
