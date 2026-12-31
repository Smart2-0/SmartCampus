package com.smartcampus.config;

import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import com.smartcampus.service.RegleDeliberation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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
    private EtudiantRepository etudiantRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private SemestreRepository semestreRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private NoteRepository noteRepository;

    private DataSeeder dataSeeder;

    @BeforeEach
    void setUp() {
        dataSeeder = new DataSeeder(utilisateurRepository, etudiantRepository, enseignantRepository, passwordEncoder,
                filiereRepository, semestreRepository, moduleRepository, noteRepository,
                new RegleDeliberation(0.40, 0.60));
    }

    @Test
    void runSeedsFormationsAccountsStudentsAndGradesWhenDatabaseIsEmpty() {
        Filiere ilsi = new Filiere("ILSI", "Ingenierie Logicielle", null);
        Filiere gind = new Filiere("GIND", "Genie Industriel", null);
        Semestre s7 = new Semestre("S7", "2026-2027", ilsi);
        Semestre s8 = new Semestre("S8", "2026-2027", ilsi);
        Etudiant demoStudent = new Etudiant("El Idrissi", "Youssef", DataSeeder.DEMO_STUDENT_EMAIL, "hash",
                "DEMO-ETU-001", LocalDate.of(2003, 5, 14), "INSCRIT", ilsi);

        when(filiereRepository.count()).thenReturn(0L);
        when(filiereRepository.save(any(Filiere.class))).thenAnswer(inv -> inv.getArgument(0));
        when(semestreRepository.save(any(Semestre.class))).thenAnswer(inv -> inv.getArgument(0));
        when(filiereRepository.findByCodeIgnoreCase("ILSI")).thenReturn(Optional.of(ilsi));
        when(filiereRepository.findByCodeIgnoreCase("GIND")).thenReturn(Optional.of(gind));
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
        when(etudiantRepository.existsByCne(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-pass");
        when(noteRepository.count()).thenReturn(0L);
        when(etudiantRepository.findByEmail(DataSeeder.DEMO_STUDENT_EMAIL)).thenReturn(Optional.of(demoStudent));
        List<Module> seededModules = List.of(
                new Module("INF-401", "Architecture Microservices", 2.0, 4, s7),
                new Module("INF-402", "Genie Logiciel et Qualite", 2.0, 4, s7),
                new Module("INF-403", "Intelligence Artificielle", 1.5, 3, s8),
                new Module("INF-404", "Securite et Cloud Computing", 1.5, 3, s8)
        );
        when(moduleRepository.findAll()).thenReturn(seededModules);
        when(enseignantRepository.save(any(Enseignant.class))).thenAnswer(inv -> inv.getArgument(0));

        dataSeeder.run();

        verify(filiereRepository, times(2)).save(any(Filiere.class));
        verify(semestreRepository, times(2)).save(any(Semestre.class));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Module>> modulesCaptor = ArgumentCaptor.forClass(List.class);
        verify(moduleRepository, times(2)).saveAll(modulesCaptor.capture());
        assertThat(modulesCaptor.getAllValues().get(0)).hasSize(4);

        // Admin : compte simple ; enseignante et etudiants : vrais profils metier.
        verify(utilisateurRepository, times(1)).save(any(Utilisateur.class));
        ArgumentCaptor<Enseignant> teacherCaptor = ArgumentCaptor.forClass(Enseignant.class);
        verify(enseignantRepository).save(teacherCaptor.capture());
        Enseignant teacher = teacherCaptor.getValue();
        assertThat(teacher.getMatricule()).isEqualTo("ENS-DEMO-001");
        assertThat(seededModules.get(0).getEnseignant()).isSameAs(teacher);
        assertThat(seededModules.get(1).getEnseignant()).isSameAs(teacher);
        assertThat(seededModules.get(2).getEnseignant()).isNull();

        ArgumentCaptor<Etudiant> studentsCaptor = ArgumentCaptor.forClass(Etudiant.class);
        verify(etudiantRepository, times(3)).save(studentsCaptor.capture());
        assertThat(studentsCaptor.getAllValues())
                .extracting(Etudiant::getCne)
                .containsExactly("DEMO-ETU-001", "DEMO-ETU-002", "DEMO-ETU-003");
        assertThat(studentsCaptor.getAllValues().get(2).getFiliere()).isSameAs(gind);

        ArgumentCaptor<Note> notesCaptor = ArgumentCaptor.forClass(Note.class);
        verify(noteRepository, times(3)).save(notesCaptor.capture());
        Note inf401 = notesCaptor.getAllValues().get(0);
        assertThat(inf401.getModule().getCode()).isEqualTo("INF-401");
        assertThat(inf401.getMoyenneModule()).isEqualTo(14.9);
        assertThat(inf401.getStatutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
        Note inf403 = notesCaptor.getAllValues().get(2);
        assertThat(inf403.getMoyenneModule()).isEqualTo(9.8);
        assertThat(inf403.getStatutDeliberation()).isEqualTo(StatutDeliberation.RATTRAPAGE);
    }

    @Test
    void runSkipsEverythingThatAlreadyExists() {
        when(filiereRepository.count()).thenReturn(2L);
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(true);
        when(noteRepository.count()).thenReturn(3L);

        dataSeeder.run();

        verify(filiereRepository, never()).save(any(Filiere.class));
        verify(semestreRepository, never()).save(any(Semestre.class));
        verify(moduleRepository, never()).saveAll(any());
        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
        verify(enseignantRepository, never()).save(any(Enseignant.class));
        verify(etudiantRepository, never()).save(any(Etudiant.class));
        verify(noteRepository, never()).save(any(Note.class));
    }

    @Test
    void runDoesNotSeedGradesWhenDemoStudentIsALegacyAccountWithoutStudentRecord() {
        when(filiereRepository.count()).thenReturn(2L);
        when(utilisateurRepository.existsByEmail(anyString())).thenReturn(true);
        when(noteRepository.count()).thenReturn(0L);
        when(etudiantRepository.findByEmail(DataSeeder.DEMO_STUDENT_EMAIL)).thenReturn(Optional.empty());

        dataSeeder.run();

        verify(noteRepository, never()).save(any(Note.class));
    }
}
