package com.smartcampus.service;

import com.smartcampus.dto.AuthResponse;
import com.smartcampus.dto.LoginRequest;
import com.smartcampus.dto.UserProfileResponse;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import com.smartcampus.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginSuccessReturnsAuthResponseWithJwt() {
        Utilisateur user = new Utilisateur("Alami", "Karim", "admin@smartcampus.ma", "hashed", Role.ADMIN, true);
        user.setId(1L);

        UserDetails userDetails = User.builder()
                .username("admin@smartcampus.ma")
                .password("hashed")
                .authorities("ROLE_ADMIN")
                .build();
        Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(eq(Map.of("role", "ADMIN", "userId", 1L)), eq(userDetails)))
                .thenReturn("mock-jwt-token");

        AuthResponse response = authService.login(new LoginRequest("  ADMIN@smartcampus.ma ", "Admin@2026"));

        assertThat(response.token()).isEqualTo("mock-jwt-token");
        assertThat(response.type()).isEqualTo("Bearer");
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("admin@smartcampus.ma");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void loginThrowsBadCredentialsWhenAuthenticationFails() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@smartcampus.ma", "wrong")))
                .isInstanceOf(BadCredentialsException.class);

        verify(jwtService, never()).generateToken(any(), any());
    }

    @Test
    void loginThrowsBadCredentialsWhenUserNotFoundAfterAuth() {
        UserDetails userDetails = User.builder()
                .username("ghost@smartcampus.ma")
                .password("hashed")
                .authorities("ROLE_ETUDIANT")
                .build();
        Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(utilisateurRepository.findByEmail("ghost@smartcampus.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@smartcampus.ma", "pass")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void getCurrentUserReturnsProfile() {
        Utilisateur user = new Utilisateur("Bennani", "Salma", "enseignant@smartcampus.ma", "hashed", Role.ENSEIGNANT, true);
        user.setId(2L);
        when(utilisateurRepository.findByEmail("enseignant@smartcampus.ma")).thenReturn(Optional.of(user));

        UserProfileResponse profile = authService.getCurrentUser("enseignant@smartcampus.ma");

        assertThat(profile.id()).isEqualTo(2L);
        assertThat(profile.nom()).isEqualTo("Bennani");
        assertThat(profile.role()).isEqualTo(Role.ENSEIGNANT);
        assertThat(profile.actif()).isTrue();
        assertThat(profile.roleModifiable()).isTrue();
    }

    @Test
    void getCurrentUserThrowsWhenNotFound() {
        when(utilisateurRepository.findByEmail("inconnu@smartcampus.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getCurrentUser("inconnu@smartcampus.ma"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
