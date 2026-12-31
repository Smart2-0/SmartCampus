package com.smartcampus.service;

import com.smartcampus.config.ConfigurationPlanning;
import com.smartcampus.dto.GenerationEmploiDuTempsResponse;
import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.TypeSeance;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanificationServiceTest {

    private static final String ANNEE = "2026-2027";
    private static final LocalTime H0830 = LocalTime.of(8, 30);
    private static final LocalTime H1030 = LocalTime.of(10, 30);
    private static final LocalTime H1045 = LocalTime.of(10, 45);

    @Mock
    private SeanceRepository seanceRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private SemestreRepository semestreRepository;

    private PlanificationService service;
    private Filiere ilsi;
    private Semestre s7;
    private Enseignant karim;
    private Enseignant nadia;

    @BeforeEach
    void setUp() {
        service = new PlanificationService(seanceRepository, moduleRepository, semestreRepository,
                new ConfigurationPlanning("A101,A102", "08:30-10:30,10:45-12:45"));
        ilsi = new Filiere("ILSI", "Ingenierie Logicielle", null);
        ilsi.setId(1L);
        s7 = semestre(10L, "S7");
        karim = enseignant(50L, "Karim", "Benali", true);
        nadia = enseignant(51L, "Nadia", "Alaoui", true);
    }

    @Test
    void generationSpreadsModulesOverTheWeekWithoutAnyConflict() {
        Module m1 = module(100L, "INF-401", s7, karim);
        Module m2 = module(101L, "INF-402", s7, karim);
        Module m3 = module(102L, "INF-403", s7, nadia);
        stubGeneration(s7, List.of(m3, m1, m2), new ArrayList<>());

        GenerationEmploiDuTempsResponse result = service.generer(10L, false);

        assertThat(result.seancesCreees()).isEqualTo(3);
        assertThat(result.modulesNonPlanifies()).isEmpty();
        // Un jour different par module : la charge du semestre est equilibree sur la semaine.
        assertThat(result.seances()).extracting(SeanceResponse::moduleCode, SeanceResponse::jour)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("INF-401", JourSemaine.LUNDI),
                        org.assertj.core.groups.Tuple.tuple("INF-402", JourSemaine.MARDI),
                        org.assertj.core.groups.Tuple.tuple("INF-403", JourSemaine.MERCREDI));
        assertThat(result.seances()).allSatisfy(seance -> {
            assertThat(seance.typeSeance()).isEqualTo(TypeSeance.COURS);
            assertThat(seance.heureDebut()).isEqualTo(H0830);
            assertThat(seance.salle()).isEqualTo("A101");
        });
        verify(seanceRepository).saveAll(anyList());
    }

    @Test
    void modulesWithoutActiveTeacherAreReportedInsteadOfBlockingTheGeneration() {
        Module sansEnseignant = module(100L, "INF-401", s7, null);
        Module enseignantDesactive = module(101L, "INF-402", s7, enseignant(52L, "Omar", "Idrissi", false));
        Module planifiable = module(102L, "INF-403", s7, nadia);
        stubGeneration(s7, List.of(sansEnseignant, enseignantDesactive, planifiable), new ArrayList<>());

        GenerationEmploiDuTempsResponse result = service.generer(10L, false);

        assertThat(result.seancesCreees()).isEqualTo(1);
        assertThat(result.modulesNonPlanifies())
                .extracting(nonPlanifie -> nonPlanifie.moduleCode())
                .containsExactly("INF-401", "INF-402");
        assertThat(result.modulesNonPlanifies().get(0).raison()).contains("enseignant");
    }

    @Test
    void teacherAlreadyTeachingAnotherSemesterOfTheSamePeriodIsNotDoubleBooked() {
        Semestre s9 = semestre(11L, "S9");
        Seance occupee = seance(900L, JourSemaine.LUNDI, H0830, H1030, "B201", module(200L, "INF-901", s9, karim));
        Module inf401 = module(100L, "INF-401", s7, karim);
        stubGeneration(s7, List.of(inf401), new ArrayList<>(List.of(occupee)));

        SeanceResponse placee = service.generer(10L, false).seances().get(0);

        // Le lundi 08:30 est pris par Karim en S9 : la seance passe au creneau suivant.
        assertThat(placee.jour()).isEqualTo(JourSemaine.LUNDI);
        assertThat(placee.heureDebut()).isEqualTo(H1045);
    }

    @Test
    void semestersOfDifferentPeriodsCanShareTheSameRoomAndSlot() {
        Semestre s8 = semestre(12L, "S8");
        Seance automne = seance(900L, JourSemaine.LUNDI, H0830, H1030, "A101", module(200L, "INF-801", s8, karim));
        Module inf401 = module(100L, "INF-401", s7, karim);
        stubGeneration(s7, List.of(inf401), new ArrayList<>(List.of(automne)));

        SeanceResponse placee = service.generer(10L, false).seances().get(0);

        assertThat(placee.jour()).isEqualTo(JourSemaine.LUNDI);
        assertThat(placee.heureDebut()).isEqualTo(H0830);
        assertThat(placee.salle()).isEqualTo("A101");
    }

    @Test
    void generationKeepsAlreadyPlannedModulesUnlessReplacementIsRequested() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        Seance existante = seance(900L, JourSemaine.JEUDI, H0830, H1030, "A102", inf401);
        stubGeneration(s7, List.of(inf401), new ArrayList<>(List.of(existante)));

        GenerationEmploiDuTempsResponse conservee = service.generer(10L, false);
        assertThat(conservee.seancesCreees()).isZero();
        assertThat(conservee.seances()).extracting(SeanceResponse::jour).containsExactly(JourSemaine.JEUDI);
        verify(seanceRepository, never()).deleteAll(anyList());

        GenerationEmploiDuTempsResponse remplacee = service.generer(10L, true);
        assertThat(remplacee.seancesSupprimees()).isEqualTo(1);
        assertThat(remplacee.seancesCreees()).isEqualTo(1);
        assertThat(remplacee.seances()).extracting(SeanceResponse::jour).containsExactly(JourSemaine.LUNDI);
        verify(seanceRepository).deleteAll(List.of(existante));
    }

    @Test
    void moduleIsReportedWhenEverySlotOfTheWeekIsTaken() {
        // 1 salle x 1 creneau x 5 jours : le 6e module du semestre ne peut pas etre place.
        service = new PlanificationService(seanceRepository, moduleRepository, semestreRepository,
                new ConfigurationPlanning("A101", "08:30-10:30"));
        List<Module> modules = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            modules.add(module(100L + i, "INF-40" + i, s7, enseignant(60L + i, "Prof" + i, "Nom" + i, true)));
        }
        stubGeneration(s7, modules, new ArrayList<>());

        GenerationEmploiDuTempsResponse result = service.generer(10L, false);

        assertThat(result.seancesCreees()).isEqualTo(5);
        assertThat(result.modulesNonPlanifies()).singleElement()
                .satisfies(nonPlanifie -> assertThat(nonPlanifie.raison()).contains("Aucun créneau libre"));
    }

    @Test
    void manualSessionIsRejectedWithAnExplicitReasonWhenTheRoomIsTaken() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        Module inf402 = module(101L, "INF-402", s7, nadia);
        Seance occupee = seance(900L, JourSemaine.MARDI, H0830, H1030, "A101", inf402);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(seanceRepository.findByAnneeUniversitaire(ANNEE)).thenReturn(List.of(occupee));

        SeanceRequest chevauchement = new SeanceRequest(JourSemaine.MARDI, LocalTime.of(9, 0), LocalTime.of(11, 0),
                " a101 ", TypeSeance.TD, 100L, null);

        assertThatThrownBy(() -> service.creer(chevauchement))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Conflit de salle")
                .hasMessageContaining("INF-402");
        verify(seanceRepository, never()).save(any());
    }

    @Test
    void manualSessionOfTheSameSemesterAtTheSameTimeIsAGroupConflict() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        Module inf402 = module(101L, "INF-402", s7, nadia);
        Seance occupee = seance(900L, JourSemaine.MARDI, H0830, H1030, "A102", inf402);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(seanceRepository.findByAnneeUniversitaire(ANNEE)).thenReturn(List.of(occupee));

        assertThatThrownBy(() -> service.creer(new SeanceRequest(JourSemaine.MARDI, H0830, H1030, "A101",
                TypeSeance.COURS, 100L, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Conflit de semestre");
    }

    @Test
    void manualSessionIsSavedWhenFreeAndValidated() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(seanceRepository.findByAnneeUniversitaire(ANNEE)).thenReturn(List.of());
        when(seanceRepository.save(any(Seance.class))).thenAnswer(invocation -> {
            Seance seance = invocation.getArgument(0);
            seance.setId(901L);
            return seance;
        });

        SeanceResponse created = service.creer(new SeanceRequest(JourSemaine.VENDREDI, H0830, H1030, " B201 ",
                TypeSeance.TP, 100L, 50L));

        assertThat(created.id()).isEqualTo(901L);
        assertThat(created.salle()).isEqualTo("B201");
        assertThat(created.enseignantNomComplet()).isEqualTo("Karim Benali");
        assertThat(created.semestreCode()).isEqualTo("S7");
    }

    @Test
    void manualSessionRulesOnHoursAndTeacherAreEnforced() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        Module sansEnseignant = module(101L, "INF-402", s7, null);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(moduleRepository.findById(101L)).thenReturn(Optional.of(sansEnseignant));

        assertThatThrownBy(() -> service.creer(new SeanceRequest(JourSemaine.LUNDI, H1030, H0830, "A101",
                TypeSeance.COURS, 100L, null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("heure de début");
        assertThatThrownBy(() -> service.creer(new SeanceRequest(JourSemaine.LUNDI, H0830, H1030, "A101",
                TypeSeance.COURS, 101L, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Affectez d'abord un enseignant");
        assertThatThrownBy(() -> service.creer(new SeanceRequest(JourSemaine.LUNDI, H0830, H1030, "A101",
                TypeSeance.COURS, 100L, 51L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("n'est pas celui affecté");
    }

    @Test
    void movingASessionDoesNotConflictWithItself() {
        Module inf401 = module(100L, "INF-401", s7, karim);
        Seance existante = seance(900L, JourSemaine.LUNDI, H0830, H1030, "A101", inf401);
        when(seanceRepository.findById(900L)).thenReturn(Optional.of(existante));
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(seanceRepository.findByAnneeUniversitaire(ANNEE)).thenReturn(List.of(existante));
        when(seanceRepository.save(existante)).thenReturn(existante);

        SeanceResponse moved = service.modifier(900L, new SeanceRequest(JourSemaine.LUNDI, LocalTime.of(9, 30),
                LocalTime.of(11, 30), "A101", TypeSeance.COURS, 100L, null));

        assertThat(moved.heureDebut()).isEqualTo(LocalTime.of(9, 30));
        assertThat(existante.getHeureFin()).isEqualTo(LocalTime.of(11, 30));
    }

    @Test
    void configurationRejectsMalformedSlots() {
        assertThatThrownBy(() -> new ConfigurationPlanning("A101", "10:30-08:30"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("10:30-08:30");
        assertThatThrownBy(() -> new ConfigurationPlanning(" , ", "08:30-10:30"))
                .isInstanceOf(IllegalStateException.class);

        ConfigurationPlanning configuration = new ConfigurationPlanning("A101, A102,A101", "08:30-10:30");
        assertThat(configuration.salles()).containsExactly("A101", "A102");
        assertThat(service.configuration().jours()).hasSize(5);
    }

    private void stubGeneration(Semestre semestre, List<Module> modules, List<Seance> existantes) {
        when(semestreRepository.findById(semestre.getId())).thenReturn(Optional.of(semestre));
        when(seanceRepository.findByAnneeUniversitaire(semestre.getAnneeUniversitaire()))
                .thenAnswer(invocation -> new ArrayList<>(existantes));
        when(moduleRepository.findBySemestreId(semestre.getId())).thenReturn(modules);
        when(seanceRepository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Seance> seances = invocation.getArgument(0);
            long id = 1000L;
            for (Seance seance : seances) {
                seance.setId(id++);
            }
            return seances;
        });
    }

    private Semestre semestre(Long id, String code) {
        Semestre semestre = new Semestre(code, ANNEE, ilsi);
        semestre.setId(id);
        return semestre;
    }

    private Module module(Long id, String code, Semestre semestre, Enseignant enseignant) {
        Module module = new Module(code, "Intitule " + code, 2.0, 4, semestre);
        module.setId(id);
        module.setEnseignant(enseignant);
        return module;
    }

    private Enseignant enseignant(Long id, String prenom, String nom, boolean actif) {
        Enseignant enseignant = new Enseignant(nom, prenom, prenom.toLowerCase() + "@smartcampus.ma", "hash",
                "ENS-" + id, "Informatique", "Professeur");
        enseignant.setId(id);
        enseignant.setActif(actif);
        return enseignant;
    }

    private Seance seance(Long id, JourSemaine jour, LocalTime debut, LocalTime fin, String salle, Module module) {
        Seance seance = new Seance(jour, debut, fin, salle, TypeSeance.COURS, module);
        seance.setId(id);
        return seance;
    }
}
