package com.smartcampus.service;

import com.smartcampus.dto.AdminDashboardResponse;
import com.smartcampus.dto.EffectifFiliereResponse;
import com.smartcampus.dto.EmploiDuTempsResponse;
import com.smartcampus.dto.EnseignantDashboardResponse;
import com.smartcampus.dto.EtudiantDashboardResponse;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.MoyenneModuleResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private EtudiantRepository etudiantRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private FiliereRepository filiereRepository;
    @Mock
    private ModuleRepository moduleRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private HistoriqueAcademiqueService historiqueAcademiqueService;
    @Mock
    private EmploiDuTempsService emploiDuTempsService;

    @InjectMocks
    private DashboardService service;

    @Test
    void theAdminSeesKpisComputedInTheDatabase() {
        connecte(1L, "admin@smartcampus.ma", Role.ADMIN);
        when(noteRepository.countByMoyenneModuleIsNotNull()).thenReturn(4L);
        when(noteRepository.countByStatutDeliberation(StatutDeliberation.ADMIS)).thenReturn(3L);
        when(noteRepository.moyenneGenerale()).thenReturn(12.345);
        when(etudiantRepository.effectifsParFiliere()).thenReturn(List.of(
                new EffectifFiliereResponse("ILSI", 2L), new EffectifFiliereResponse("GIND", 1L)));
        when(etudiantRepository.countByActifTrueAndFiliereIsNull()).thenReturn(1L);
        when(etudiantRepository.countByActifTrue()).thenReturn(4L);
        when(enseignantRepository.countByActifTrue()).thenReturn(2L);
        when(filiereRepository.count()).thenReturn(2L);
        when(moduleRepository.count()).thenReturn(4L);

        Object stats = service.stats("admin@smartcampus.ma");

        assertThat(stats).isInstanceOfSatisfying(AdminDashboardResponse.class, admin -> {
            assertThat(admin.profil()).isEqualTo("ADMIN");
            assertThat(admin.totalEtudiants()).isEqualTo(4);
            assertThat(admin.totalEnseignants()).isEqualTo(2);
            assertThat(admin.tauxReussite()).isEqualTo(75.0);
            assertThat(admin.moyenneGenerale()).isEqualTo(12.35);
            assertThat(admin.etudiantsParFiliere()).extracting(EffectifFiliereResponse::filiere)
                    .containsExactly("ILSI", "GIND", "Non affecté");
        });
    }

    @Test
    void withoutGradesTheRateAndAverageAreEmpty() {
        when(noteRepository.countByMoyenneModuleIsNotNull()).thenReturn(0L);
        when(noteRepository.moyenneGenerale()).thenReturn(null);
        when(etudiantRepository.effectifsParFiliere()).thenReturn(List.of());

        AdminDashboardResponse admin = service.admin();

        assertThat(admin.tauxReussite()).isNull();
        assertThat(admin.moyenneGenerale()).isNull();
        assertThat(admin.etudiantsParFiliere()).isEmpty();
    }

    @Test
    void theTeacherSeesTheGradingProgressOfTheirModules() {
        connecte(20L, "enseignant@smartcampus.ma", Role.ENSEIGNANT);
        Filiere ilsi = new Filiere("ILSI", "Ingenierie Logicielle", null);
        ilsi.setId(1L);
        Semestre s7 = new Semestre("S7", "2026-2027", ilsi);
        Module inf401 = module(100L, "INF-401", s7);
        Module inf402 = module(101L, "INF-402", s7);
        when(moduleRepository.findByEnseignantIdOrderByCodeAsc(20L)).thenReturn(List.of(inf401, inf402));
        when(etudiantRepository.countByFiliereIdAndActifTrue(1L)).thenReturn(2L);
        when(noteRepository.countNotesCompletes(100L)).thenReturn(2L);
        when(noteRepository.countNotesCompletes(101L)).thenReturn(1L);
        when(noteRepository.moyenneDuModule(100L)).thenReturn(13.45);
        when(noteRepository.moyenneDuModule(101L)).thenReturn(null);
        when(noteRepository.moyenneDesModulesDe(20L)).thenReturn(13.0);

        Object stats = service.stats("enseignant@smartcampus.ma");

        assertThat(stats).isInstanceOfSatisfying(EnseignantDashboardResponse.class, enseignant -> {
            assertThat(enseignant.totalModules()).isEqualTo(2);
            assertThat(enseignant.etudiantsConcernes()).isEqualTo(2);
            assertThat(enseignant.notesAttendues()).isEqualTo(4);
            assertThat(enseignant.notesCompletes()).isEqualTo(3);
            assertThat(enseignant.avancementSaisie()).isEqualTo(75.0);
            assertThat(enseignant.moyenneModules()).isEqualTo(13.0);
            assertThat(enseignant.modules().get(0).moyenne()).isEqualTo(13.45);
            assertThat(enseignant.modules().get(1).moyenne()).isNull();
        });
    }

    @Test
    void theStudentSeesTheirLastCompleteSemesterAndModuleAverages() {
        connecte(30L, "etudiant@smartcampus.ma", Role.ETUDIANT);
        SemestreHistoriqueResponse s7 = new SemestreHistoriqueResponse(1L, "S7", "2026-2027", "ILSI", true, 13.55,
                StatutDeliberation.ADMIS, List.of(
                ligne("INF-401", 14.9, StatutDeliberation.ADMIS), ligne("INF-402", 12.2, StatutDeliberation.ADMIS)));
        SemestreHistoriqueResponse s8 = new SemestreHistoriqueResponse(2L, "S8", "2026-2027", "ILSI", false, null, null,
                List.of(ligne("INF-403", 9.8, StatutDeliberation.RATTRAPAGE), ligne("INF-404", null, null)));
        when(historiqueAcademiqueService.historique(30L)).thenReturn(new HistoriqueAcademiqueResponse(30L,
                "Youssef El Idrissi", "DEMO-ETU-001", "ILSI - Ingenierie Logicielle", true, List.of(s7, s8)));
        when(emploiDuTempsService.emploiEtudiant(30L, null))
                .thenReturn(new EmploiDuTempsResponse(List.of(), 1L, List.of(seance(), seance())));

        Object stats = service.stats("etudiant@smartcampus.ma");

        assertThat(stats).isInstanceOfSatisfying(EtudiantDashboardResponse.class, etudiant -> {
            assertThat(etudiant.dernierSemestre()).isEqualTo("S7 2026-2027");
            assertThat(etudiant.derniereMoyenne()).isEqualTo(13.55);
            assertThat(etudiant.derniereDecision()).isEqualTo(StatutDeliberation.ADMIS);
            assertThat(etudiant.modulesNotes()).isEqualTo(3);
            assertThat(etudiant.modulesValides()).isEqualTo(2);
            assertThat(etudiant.modulesEnAttente()).isEqualTo(1);
            assertThat(etudiant.seancesParSemaine()).isEqualTo(2);
            assertThat(etudiant.moyennesModules()).extracting(MoyenneModuleResponse::code)
                    .containsExactly("INF-401", "INF-402", "INF-403");
        });
    }

    @Test
    void aStudentWithoutCompleteSemesterHasNoDecisionYet() {
        connecte(31L, "etudiant2@smartcampus.ma", Role.ETUDIANT);
        when(historiqueAcademiqueService.historique(31L)).thenReturn(new HistoriqueAcademiqueResponse(31L,
                "Salma Amrani", "DEMO-ETU-002", null, true, List.of()));
        when(emploiDuTempsService.emploiEtudiant(31L, null)).thenReturn(new EmploiDuTempsResponse(List.of(), null, List.of()));

        EtudiantDashboardResponse etudiant = (EtudiantDashboardResponse) service.stats("etudiant2@smartcampus.ma");

        assertThat(etudiant.dernierSemestre()).isNull();
        assertThat(etudiant.derniereMoyenne()).isNull();
        assertThat(etudiant.moyennesModules()).isEmpty();
    }

    @Test
    void anUnknownAccountIsRejected() {
        when(utilisateurRepository.findByEmail("inconnu@smartcampus.ma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.stats("inconnu@smartcampus.ma")).isInstanceOf(ResponseStatusException.class);
    }

    private void connecte(Long id, String email, Role role) {
        Utilisateur utilisateur = new Utilisateur("Nom", "Prenom", email, "hash", role, true);
        utilisateur.setId(id);
        when(utilisateurRepository.findByEmail(email)).thenReturn(Optional.of(utilisateur));
    }

    private static Module module(Long id, String code, Semestre semestre) {
        Module module = new Module(code, code, 2.0, 4, semestre);
        module.setId(id);
        return module;
    }

    private static NoteHistoriqueResponse ligne(String code, Double moyenne, StatutDeliberation statut) {
        return new NoteHistoriqueResponse(null, code, code, 2.0, 4, null, null, moyenne, statut);
    }

    private static SeanceResponse seance() {
        return new SeanceResponse(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
