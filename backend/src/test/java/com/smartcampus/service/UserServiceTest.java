package com.smartcampus.service;

import com.smartcampus.dto.PasswordChangeRequest;
import com.smartcampus.dto.PasswordResetRequest;
import com.smartcampus.dto.RoleUpdateRequest;
import com.smartcampus.dto.UserCreateRequest;
import com.smartcampus.dto.UserStatusUpdateRequest;
import com.smartcampus.entity.ProfilSpecialiseTest;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class UserServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Mock
    private com.smartcampus.repository.ModuleRepository moduleRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserNormalizesEmailHashesPasswordAndReturnsSafeProfile() {
        when(utilisateurRepository.existsByEmail("nouveau@smartcampus.ma")).thenReturn(false);
        when(passwordEncoder.encode("Admin@2026")).thenReturn("bcrypt-hash");
        when(utilisateurRepository.save(any(Utilisateur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.createUser(new UserCreateRequest(
                "  El Amrani ", " Youssef ", " NOUVEAU@SmartCampus.ma ",
                "Admin@2026", Role.ADMIN
        ));

        ArgumentCaptor<Utilisateur> captor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("nouveau@smartcampus.ma");
        assertThat(captor.getValue().getMotDePasse()).isEqualTo("bcrypt-hash");
        assertThat(response.email()).isEqualTo("nouveau@smartcampus.ma");
        assertThat(response.actif()).isTrue();
        // Un administrateur ne peut recevoir aucun autre role : ENSEIGNANT et ETUDIANT exigent un profil metier.
        assertThat(response.roleModifiable()).isFalse();
    }

    @Test
    void createUserRefusesProfileRolesWithoutProfile() {
        for (Role role : List.of(Role.ENSEIGNANT, Role.ETUDIANT)) {
            assertThatThrownBy(() -> userService.createUser(new UserCreateRequest(
                    "Sans", "Profil", "sans-profil@smartcampus.ma", "Compte@2026", role
            ))).isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("400 BAD_REQUEST");
        }

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void createUserRejectsAnExistingEmail() {
        when(utilisateurRepository.existsByEmail("admin@smartcampus.ma")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(new UserCreateRequest(
                "Admin", "Test", "ADMIN@smartcampus.ma", "Admin@2026", Role.ADMIN
        ))).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void updateRolePromotesALegacyAccountWithoutProfileToAdmin() {
        Utilisateur user = user(Role.ETUDIANT, true);
        when(utilisateurRepository.findById(7L)).thenReturn(Optional.of(user));
        when(utilisateurRepository.save(user)).thenReturn(user);

        var response = userService.updateRole(7L, new RoleUpdateRequest(Role.ADMIN), "admin@smartcampus.ma");

        assertThat(response.role()).isEqualTo(Role.ADMIN);
        verify(utilisateurRepository).save(user);
    }

    @Test
    void updateStatusCanDisableAndEnableAnAccount() {
        Utilisateur user = user(Role.ETUDIANT, true);
        when(utilisateurRepository.findById(7L)).thenReturn(Optional.of(user));
        when(utilisateurRepository.save(user)).thenReturn(user);

        assertThat(userService.updateStatus(7L, new UserStatusUpdateRequest(false), "admin@smartcampus.ma").actif()).isFalse();
        assertThat(userService.updateStatus(7L, new UserStatusUpdateRequest(true), "admin@smartcampus.ma").actif()).isTrue();
    }

    @Test
    void changeOwnPasswordRequiresOldPasswordAndStoresANewHash() {
        Utilisateur user = user(Role.ETUDIANT, true);
        when(utilisateurRepository.findByEmail("etudiant@smartcampus.ma")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Ancien@2026", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("Nouveau@2026", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("Nouveau@2026")).thenReturn("new-hash");
        when(utilisateurRepository.save(user)).thenReturn(user);

        var response = userService.changeOwnPassword(
                "ETUDIANT@SmartCampus.ma",
                new PasswordChangeRequest("Ancien@2026", "Nouveau@2026")
        );

        assertThat(response.message()).contains("modifié");
        assertThat(user.getMotDePasse()).isEqualTo("new-hash");
        verify(utilisateurRepository).save(user);
    }

    @Test
    void changeOwnPasswordRejectsWrongOldPassword() {
        Utilisateur user = user(Role.ETUDIANT, true);
        when(utilisateurRepository.findByEmail("etudiant@smartcampus.ma")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Faux@2026", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changeOwnPassword(
                "etudiant@smartcampus.ma",
                new PasswordChangeRequest("Faux@2026", "Nouveau@2026")
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("400 BAD_REQUEST");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void resetPasswordStoresOnlyTheEncodedPassword() {
        Utilisateur user = user(Role.ETUDIANT, true);
        when(utilisateurRepository.findById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("Temp@2026")).thenReturn("reset-hash");
        when(utilisateurRepository.save(user)).thenReturn(user);

        userService.resetPassword(7L, new PasswordResetRequest("Temp@2026"));

        assertThat(user.getMotDePasse()).isEqualTo("reset-hash");
        verify(utilisateurRepository).save(user);
    }


    @Test
    void specializedStudentRoleCannotBeChangedWithoutChangingItsProfile() {
        ProfilSpecialiseTest student = new ProfilSpecialiseTest(
                "Test", "Student", "etudiant@smartcampus.ma", "hash", Role.ETUDIANT, true
        );
        student.setId(7L);
        when(utilisateurRepository.findById(7L)).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> userService.updateRole(
                7L, new RoleUpdateRequest(Role.ENSEIGNANT), "admin@smartcampus.ma"
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void adminCannotRemoveOwnRole() {
        Utilisateur admin = new Utilisateur(
                "Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true
        );
        admin.setId(1L);
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.updateRole(
                1L, new RoleUpdateRequest(Role.ENSEIGNANT), "ADMIN@smartcampus.ma"
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void deactivatingATeacherAccountReleasesItsModules() {
        com.smartcampus.entity.Enseignant teacher = new com.smartcampus.entity.Enseignant(
                "Bennani", "Salma", "enseignant@smartcampus.ma", "hash", "ENS-1", "GL", "PH"
        );
        teacher.setId(9L);
        com.smartcampus.entity.Module module = new com.smartcampus.entity.Module("INF-401", "Micro", 2.0, 4, null);
        module.setEnseignant(teacher);
        when(utilisateurRepository.findById(9L)).thenReturn(Optional.of(teacher));
        when(moduleRepository.findByEnseignantIdOrderByCodeAsc(9L)).thenReturn(List.of(module));
        when(utilisateurRepository.save(teacher)).thenReturn(teacher);

        userService.updateStatus(9L, new UserStatusUpdateRequest(false), "admin@smartcampus.ma");

        assertThat(teacher.getActif()).isFalse();
        assertThat(module.getEnseignant()).isNull();
    }

    @Test
    void accountWithoutProfileCannotReceiveAProfileRole() {
        Utilisateur admin = new Utilisateur(
                "Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true
        );
        admin.setId(1L);
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.updateRole(
                1L, new RoleUpdateRequest(Role.ENSEIGNANT), "autre-admin@smartcampus.ma"
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("400 BAD_REQUEST");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void adminCannotDeactivateTheirOwnAccount() {
        Utilisateur admin = new Utilisateur(
                "Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true
        );
        admin.setId(1L);
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.updateStatus(
                1L, new UserStatusUpdateRequest(false), "admin@smartcampus.ma"
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }


    @Test
    void lastActiveAdminCannotBeDeactivated() {
        Utilisateur admin = new Utilisateur(
                "Admin", "Test", "admin@smartcampus.ma", "hash", Role.ADMIN, true
        );
        admin.setId(1L);
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(utilisateurRepository.countByRoleAndActifTrueAndIdNot(Role.ADMIN, 1L)).thenReturn(0);

        assertThatThrownBy(() -> userService.updateStatus(
                1L, new UserStatusUpdateRequest(false), "autre-admin@smartcampus.ma"
        )).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    private Utilisateur user(Role role, boolean active) {
        return new Utilisateur("Test", "User", "etudiant@smartcampus.ma", "old-hash", role, active);
    }
}
