package com.smartcampus.service;

import com.smartcampus.dto.ModuleAssignmentRequest;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnseignantServiceTest {
    @Mock private UtilisateurRepository users;
    @Mock private ModuleRepository modules;
    @Mock private PasswordEncoder passwordEncoder;

    @Test
    void explicitlyAssignsModulesToTheTeacher() {
        Utilisateur teacher = mock(Utilisateur.class);
        when(teacher.getId()).thenReturn(9L);
        when(teacher.getRole()).thenReturn(Role.ENSEIGNANT);
        when(teacher.getNom()).thenReturn("Prof");
        when(teacher.getPrenom()).thenReturn("Test");
        when(teacher.getEmail()).thenReturn("prof@test.ma");
        when(teacher.getActif()).thenReturn(true);
        Module module = mock(Module.class);
        when(module.getId()).thenReturn(4L);
        when(module.getCode()).thenReturn("MAT101");
        when(module.getIntitule()).thenReturn("Mathématiques");
        Semestre semester = mock(Semestre.class);
        when(semester.getId()).thenReturn(2L);
        when(semester.getCode()).thenReturn("S1");
        Filiere filiere = mock(Filiere.class);
        when(filiere.getId()).thenReturn(1L);
        when(filiere.getIntitule()).thenReturn("ILSI");
        when(semester.getFiliere()).thenReturn(filiere);
        when(module.getSemestre()).thenReturn(semester);
        when(modules.findAllByEnseignant_IdOrderByCodeAsc(9L)).thenReturn(List.of(), List.of(module));
        when(users.findById(9L)).thenReturn(Optional.of(teacher));
        when(modules.findById(4L)).thenReturn(Optional.of(module));

        var result = new EnseignantService(users, modules, passwordEncoder)
                .assignModules(9L, new ModuleAssignmentRequest(List.of(4L)));

        assertThat(result.modules()).hasSize(1);
        verify(module).setEnseignant(teacher);
    }
}
