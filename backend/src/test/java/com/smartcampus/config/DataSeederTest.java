package com.smartcampus.config;

import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @InjectMocks
    private DataSeeder dataSeeder;

    @Test
    void runSeedsDemoAccountsAndFormationsWhenDatabaseIsEmpty() {
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-pass");
        when(filiereRepository.count()).thenReturn(0L);
        when(filiereRepository.save(any(Filiere.class))).thenAnswer(inv -> inv.getArgument(0));
        when(semestreRepository.save(any(Semestre.class))).thenAnswer(inv -> inv.getArgument(0));

        dataSeeder.run();

        verify(utilisateurRepository, times(3)).save(any(Utilisateur.class));
        verify(filiereRepository, times(2)).save(any(Filiere.class));
        verify(semestreRepository, times(2)).save(any(Semestre.class));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Module>> modulesCaptor = ArgumentCaptor.forClass(List.class);
        verify(moduleRepository, times(1)).saveAll(modulesCaptor.capture());
        assertThat(modulesCaptor.getValue()).hasSize(4);
    }

    @Test
    void runSkipsAccountsAndFormationsThatAlreadyExist() {
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(true);
        when(filiereRepository.count()).thenReturn(2L);

        dataSeeder.run();

        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
        verify(filiereRepository, never()).save(any(Filiere.class));
        verify(semestreRepository, never()).save(any(Semestre.class));
        verify(moduleRepository, never()).saveAll(any());
    }
}
