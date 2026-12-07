package com.smartcampus.config;

import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DataSeeder dataSeeder;

    @Test
    void runSeedsThreeDemoAccountsWhenDatabaseIsEmpty() {
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-pass");

        dataSeeder.run();

        verify(utilisateurRepository, times(3)).save(any(Utilisateur.class));
    }

    @Test
    void runSkipsAccountsThatAlreadyExist() {
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(true);

        dataSeeder.run();

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }
}
