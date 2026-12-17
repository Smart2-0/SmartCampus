package com.smartcampus.service;

import com.smartcampus.dto.EtudiantCreateRequest;
import com.smartcampus.dto.EtudiantUpdateRequest;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Role;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantServiceTest {

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private EtudiantService etudiantService;

    @Test
    void createBuildsStudentAccountAndHashesPassword() {
        when(utilisateurRepository.existsByEmail("youssef@smartcampus.ma")).thenReturn(false);
        when(etudiantRepository.existsByCne("M130012345")).thenReturn(false);
        when(passwordEncoder.encode("Etudiant@2026")).thenReturn("bcrypt-hash");
        when(etudiantRepository.save(any(Etudiant.class))).thenAnswer(invocation -> {
            Etudiant student = invocation.getArgument(0);
            student.setId(12L);
            return student;
        });

        var response = etudiantService.create(new EtudiantCreateRequest(
                "El Amrani", "Youssef", " YOUSSEF@SmartCampus.ma ", "Etudiant@2026",
                "m130012345", LocalDate.of(2003, 5, 14), "INSCRIT", null
        ));

        ArgumentCaptor<Etudiant> captor = ArgumentCaptor.forClass(Etudiant.class);
        verify(etudiantRepository).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(captor.getValue().getMotDePasse()).isEqualTo("bcrypt-hash");
        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.email()).isEqualTo("youssef@smartcampus.ma");
        assertThat(response.cne()).isEqualTo("M130012345");
    }

    @Test
    void createRejectsAnEmailAlreadyUsedByAnyUser() {
        when(utilisateurRepository.existsByEmail("youssef@smartcampus.ma")).thenReturn(true);

        assertThatThrownBy(() -> etudiantService.create(new EtudiantCreateRequest(
                "El Amrani", "Youssef", "youssef@smartcampus.ma", "Etudiant@2026",
                "M130012345", LocalDate.of(2003, 5, 14), "INSCRIT", null
        ))).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(etudiantRepository, never()).save(any(Etudiant.class));
    }

    @Test
    void createRejectsDuplicateCne() {
        when(utilisateurRepository.existsByEmail("youssef@smartcampus.ma")).thenReturn(false);
        when(etudiantRepository.existsByCne("M130012345")).thenReturn(true);

        assertThatThrownBy(() -> etudiantService.create(new EtudiantCreateRequest(
                "El Amrani", "Youssef", "youssef@smartcampus.ma", "Etudiant@2026",
                "M130012345", LocalDate.of(2003, 5, 14), "INSCRIT", null
        ))).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(etudiantRepository, never()).save(any(Etudiant.class));
    }

    @Test
    void listDelegatesSearchAndPaginationToRepository() {
        var pageable = PageRequest.of(0, 10);
        Etudiant student = student(1L);
        when(etudiantRepository.search("youssef", null, false, pageable))
                .thenReturn(new PageImpl<>(List.of(student), pageable, 1));

        var result = etudiantService.list(" youssef ", null, false, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).cne()).isEqualTo("M130012345");
    }

    @Test
    void updateChangesProfileWithoutChangingPassword() {
        Etudiant student = student(5L);
        when(etudiantRepository.findById(5L)).thenReturn(Optional.of(student));
        when(utilisateurRepository.existsByEmailAndIdNot("nouveau@smartcampus.ma", 5L)).thenReturn(false);
        when(etudiantRepository.existsByCneAndIdNot("M130099999", 5L)).thenReturn(false);
        when(etudiantRepository.save(student)).thenReturn(student);

        var result = etudiantService.update(5L, new EtudiantUpdateRequest(
                "Nouveau", "Nom", "nouveau@smartcampus.ma", "M130099999",
                LocalDate.of(2002, 1, 1), "DIPLOME", null
        ));

        assertThat(result.nom()).isEqualTo("Nouveau");
        assertThat(result.email()).isEqualTo("nouveau@smartcampus.ma");
        assertThat(student.getMotDePasse()).isEqualTo("old-hash");
    }

    @Test
    void deleteDeactivatesStudentAndPreservesItsAcademicRecord() {
        Etudiant student = student(3L);
        when(etudiantRepository.findById(3L)).thenReturn(Optional.of(student));
        when(etudiantRepository.save(student)).thenReturn(student);

        etudiantService.delete(3L);

        assertThat(student.getActif()).isFalse();
        verify(etudiantRepository).save(student);
        verify(etudiantRepository, never()).delete(any(Etudiant.class));
    }

    @Test
    void isOwnerComparesTheAuthenticatedEmailCaseInsensitively() {
        when(etudiantRepository.findById(9L)).thenReturn(Optional.of(student(9L)));

        assertThat(etudiantService.isOwner(9L, "ETUDIANT@SmartCampus.ma")).isTrue();
        assertThat(etudiantService.isOwner(9L, "autre@smartcampus.ma")).isFalse();
    }

    private Etudiant student(Long id) {
        Etudiant student = new Etudiant(
                "El Amrani", "Youssef", "etudiant@smartcampus.ma", "old-hash",
                "M130012345", LocalDate.of(2003, 5, 14), "INSCRIT", null
        );
        student.setId(id);
        return student;
    }
}


