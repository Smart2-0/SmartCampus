package com.smartcampus.service;

import com.smartcampus.dto.EnseignantCreateRequest;
import com.smartcampus.dto.EnseignantResponse;
import com.smartcampus.dto.EnseignantUpdateRequest;
import com.smartcampus.dto.ModuleAffecteResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnseignantServiceTest {

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EnseignantService service;

    private Semestre s7;
    private Module inf401;
    private Module inf402;

    @BeforeEach
    void setUp() {
        Filiere ilsi = new Filiere("ILSI", "Ingenierie logicielle", null);
        ilsi.setId(1L);
        s7 = new Semestre("S7", "2026-2027", ilsi);
        s7.setId(10L);
        inf401 = module(100L, "INF-401");
        inf402 = module(101L, "INF-402");
        lenient().when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        lenient().when(moduleRepository.findById(101L)).thenReturn(Optional.of(inf402));
        // Les modules affectes sont relus depuis l'etat des entites (comme le ferait la base apres flush).
        lenient().when(moduleRepository.findByEnseignantIdOrderByCodeAsc(anyLong())).thenAnswer(invocation -> {
            Long teacherId = invocation.getArgument(0);
            List<Module> assigned = new ArrayList<>();
            for (Module module : List.of(inf401, inf402)) {
                if (module.getEnseignant() != null && module.getEnseignant().getId().equals(teacherId)) {
                    assigned.add(module);
                }
            }
            return assigned;
        });
    }

    @Test
    void createNormalizesIdentityHashesPasswordAndAssignsModulesInOneCall() {
        when(utilisateurRepository.existsByEmail("k.bennani@smartcampus.ma")).thenReturn(false);
        when(enseignantRepository.existsByMatriculeIgnoreCase("ENS-2026-01")).thenReturn(false);
        when(passwordEncoder.encode("Enseignant@2026")).thenReturn("bcrypt-hash");
        when(enseignantRepository.save(any(Enseignant.class))).thenAnswer(invocation -> {
            Enseignant saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        EnseignantResponse response = service.create(new EnseignantCreateRequest(
                " Bennani ", " Karim ", " K.Bennani@SmartCampus.ma ", "Enseignant@2026",
                " ens-2026-01 ", "Genie Logiciel", "Professeur Habilite", List.of(100L, 101L)
        ));

        assertThat(response.email()).isEqualTo("k.bennani@smartcampus.ma");
        assertThat(response.matricule()).isEqualTo("ENS-2026-01");
        assertThat(response.modules()).extracting(ModuleAffecteResponse::code).containsExactly("INF-401", "INF-402");
        assertThat(inf401.getEnseignant().getId()).isEqualTo(7L);
    }

    @Test
    void createRejectsDuplicateEmailOrMatricule() {
        when(utilisateurRepository.existsByEmail("pris@smartcampus.ma")).thenReturn(true);
        assertThatThrownBy(() -> service.create(createRequest("pris@smartcampus.ma", "ENS-1", null)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("409");

        when(utilisateurRepository.existsByEmail("libre@smartcampus.ma")).thenReturn(false);
        when(enseignantRepository.existsByMatriculeIgnoreCase("ENS-1")).thenReturn(true);
        assertThatThrownBy(() -> service.create(createRequest("libre@smartcampus.ma", "ENS-1", null)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("matricule");

        verify(enseignantRepository, never()).save(any(Enseignant.class));
    }

    @Test
    void moduleAlreadyTaughtByAnotherTeacherIsNotSilentlyReassigned() {
        Enseignant other = teacher(8L, "Autre", true);
        inf401.setEnseignant(other);
        Enseignant teacher = teacher(7L, "Nouveau", true);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));

        assertThatThrownBy(() -> service.affecterModules(7L, List.of(100L)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409")
                .hasMessageContaining("INF-401")
                .hasMessageContaining("Salma Autre");

        assertThat(inf401.getEnseignant()).isSameAs(other);
        verify(moduleRepository, never()).saveAll(any());
    }

    @Test
    void assignmentReplacesPreviousModules() {
        Enseignant teacher = teacher(7L, "Bennani", true);
        inf401.setEnseignant(teacher);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));

        EnseignantResponse response = service.affecterModules(7L, List.of(101L));

        assertThat(inf401.getEnseignant()).isNull();
        assertThat(inf402.getEnseignant()).isSameAs(teacher);
        assertThat(response.modules()).extracting(ModuleAffecteResponse::code).containsExactly("INF-402");
    }

    @Test
    void deactivatedTeacherCannotReceiveModulesButCanBeEmptied() {
        Enseignant teacher = teacher(7L, "Bennani", false);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));

        assertThatThrownBy(() -> service.affecterModules(7L, List.of(100L)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("désactivé");

        assertThat(service.affecterModules(7L, List.of()).modules()).isEmpty();
    }

    @Test
    void duplicateOrUnknownModulesAreRejected() {
        Enseignant teacher = teacher(7L, "Bennani", true);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));
        when(moduleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.affecterModules(7L, List.of(100L, 100L)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400");
        assertThatThrownBy(() -> service.affecterModules(7L, List.of(999L)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
    }

    @Test
    void deactivationKeepsTheAccountAndReleasesModules() {
        Enseignant teacher = teacher(7L, "Bennani", true);
        inf401.setEnseignant(teacher);
        inf402.setEnseignant(teacher);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));

        service.desactiver(7L);

        assertThat(teacher.getActif()).isFalse();
        assertThat(inf401.getEnseignant()).isNull();
        assertThat(inf402.getEnseignant()).isNull();
        verify(enseignantRepository).save(teacher);
    }

    @Test
    void updateWithoutModuleListKeepsAssignments() {
        Enseignant teacher = teacher(7L, "Bennani", true);
        inf401.setEnseignant(teacher);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(teacher));
        when(utilisateurRepository.existsByEmailAndIdNot("salma@smartcampus.ma", 7L)).thenReturn(false);
        when(enseignantRepository.existsByMatriculeIgnoreCaseAndIdNot("ENS-7", 7L)).thenReturn(false);
        when(enseignantRepository.save(teacher)).thenReturn(teacher);

        EnseignantResponse response = service.update(7L, new EnseignantUpdateRequest(
                "Bennani", "Salma", "salma@smartcampus.ma", "ens-7", "IA", "MCA", null));

        assertThat(response.specialite()).isEqualTo("IA");
        assertThat(response.modules()).extracting(ModuleAffecteResponse::code).containsExactly("INF-401");
    }

    @Test
    void unknownTeacherIsNotFound() {
        when(enseignantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
    }

    private EnseignantCreateRequest createRequest(String email, String matricule, List<Long> moduleIds) {
        return new EnseignantCreateRequest("Nom", "Prenom", email, "Enseignant@2026", matricule,
                "Genie Logiciel", "MCA", moduleIds);
    }

    private Enseignant teacher(Long id, String nom, boolean actif) {
        Enseignant teacher = new Enseignant(nom, "Salma", nom.toLowerCase() + "@smartcampus.ma", "hash",
                "ENS-" + id, "Genie Logiciel", "MCA");
        teacher.setId(id);
        teacher.setActif(actif);
        return teacher;
    }

    private Module module(Long id, String code) {
        Module module = new Module(code, "Module " + code, 2.0, 4, s7);
        module.setId(id);
        return module;
    }
}
