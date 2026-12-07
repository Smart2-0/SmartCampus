package com.smartcampus.security;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsernameReturnsEnabledUserDetails() {
        Utilisateur user = new Utilisateur("Alami", "Karim", "admin@smartcampus.ma", "hashed", Role.ADMIN, true);
        when(utilisateurRepository.findByEmail("admin@smartcampus.ma")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("admin@smartcampus.ma");

        assertThat(details.getUsername()).isEqualTo("admin@smartcampus.ma");
        assertThat(details.getPassword()).isEqualTo("hashed");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsernameThrowsWhenNotFound() {
        when(utilisateurRepository.findByEmail("absent@smartcampus.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("absent@smartcampus.ma"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
