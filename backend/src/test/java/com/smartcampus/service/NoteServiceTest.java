package com.smartcampus.service;

import com.smartcampus.dto.FeuilleNotesResponse;
import com.smartcampus.dto.LigneNoteResponse;
import com.smartcampus.dto.ModuleSaisieResponse;
import com.smartcampus.dto.NoteRequest;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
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
class NoteServiceTest {

    private static final String ADMIN = "admin@smartcampus.ma";
    private static final String TITULAIRE = "salma.bennani@smartcampus.ma";
    private static final String AUTRE_ENSEIGNANT = "karim@smartcampus.ma";

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    private NoteService service;
    private Filiere ilsi;
    private Filiere gind;
    private Module inf401;
    private Enseignant titulaire;

    @BeforeEach
    void setUp() {
        service = new NoteService(noteRepository, moduleRepository, etudiantRepository, utilisateurRepository,
                new RegleDeliberation(0.40, 0.60));
        ilsi = filiere(1L, "ILSI");
        gind = filiere(2L, "GIND");
        Semestre s7 = new Semestre("S7", "2026-2027", ilsi);
        s7.setId(10L);
        titulaire = enseignant(20L, TITULAIRE);
        inf401 = new Module("INF-401", "Architecture Microservices", 2.0, 4, s7);
        inf401.setId(100L);
        inf401.setEnseignant(titulaire);
    }

    @Test
    void theTeacherCreatesANoteAndTheAverageIsComputed() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(30L)).thenReturn(Optional.of(youssef));
        when(noteRepository.findByEtudiant_IdAndModule_Id(30L, 100L)).thenReturn(Optional.empty());
        when(noteRepository.saveAndFlush(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NoteService.NoteEnregistree resultat = service.enregistrer(new NoteRequest(30L, 100L, 14.0, 15.5), TITULAIRE);

        assertThat(resultat.creee()).isTrue();
        assertThat(resultat.note().moyenneModule()).isEqualTo(14.9);
        assertThat(resultat.note().statutDeliberation()).isEqualTo(StatutDeliberation.ADMIS);
        assertThat(resultat.note().saisiePar()).isEqualTo("Salma Bennani");
        assertThat(resultat.note().etudiantNom()).isEqualTo("Youssef El Idrissi");
    }

    @Test
    void savingAgainUpdatesTheExistingNote() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        Note existante = new Note(youssef, inf401, 10.0, 10.0, titulaire);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(30L)).thenReturn(Optional.of(youssef));
        when(noteRepository.findByEtudiant_IdAndModule_Id(30L, 100L)).thenReturn(Optional.of(existante));
        when(noteRepository.saveAndFlush(existante)).thenReturn(existante);

        NoteService.NoteEnregistree resultat = service.enregistrer(new NoteRequest(30L, 100L, 6.0, 9.0), TITULAIRE);

        assertThat(resultat.creee()).isFalse();
        assertThat(existante.getMoyenneModule()).isEqualTo(7.8);
        assertThat(existante.getStatutDeliberation()).isEqualTo(StatutDeliberation.AJOURNE);
    }

    @Test
    void aPartialNoteHasNoAverageYet() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(30L)).thenReturn(Optional.of(youssef));
        when(noteRepository.findByEtudiant_IdAndModule_Id(30L, 100L)).thenReturn(Optional.empty());
        when(noteRepository.saveAndFlush(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NoteService.NoteEnregistree resultat = service.enregistrer(new NoteRequest(30L, 100L, 12.0, null), TITULAIRE);

        assertThat(resultat.note().noteCC()).isEqualTo(12.0);
        assertThat(resultat.note().moyenneModule()).isNull();
        assertThat(resultat.note().statutDeliberation()).isNull();
    }

    @Test
    void anotherTeacherCannotGradeTheModule() {
        connecte(enseignant(21L, AUTRE_ENSEIGNANT));
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));

        assertThatThrownBy(() -> service.enregistrer(new NoteRequest(30L, 100L, 12.0, 12.0), AUTRE_ENSEIGNANT))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(noteRepository, never()).saveAndFlush(any());
    }

    @Test
    void noTeacherCanGradeAModuleWithoutTitular() {
        inf401.setEnseignant(null);
        assertThatThrownBy(() -> NoteService.verifierDroitSaisie(titulaire, inf401))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void theAdminCanGradeAnyModule() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        inf401.setEnseignant(null);
        connecte(admin());
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(30L)).thenReturn(Optional.of(youssef));
        when(noteRepository.findByEtudiant_IdAndModule_Id(30L, 100L)).thenReturn(Optional.empty());
        when(noteRepository.saveAndFlush(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.enregistrer(new NoteRequest(30L, 100L, 8.0, 8.0), ADMIN).note().statutDeliberation())
                .isEqualTo(StatutDeliberation.RATTRAPAGE);
    }

    @Test
    void aStudentOfAnotherFiliereIsRefused() {
        Etudiant omar = etudiant(31L, "Tazi", "Omar", gind);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(31L)).thenReturn(Optional.of(omar));

        assertThatThrownBy(() -> service.enregistrer(new NoteRequest(31L, 100L, 12.0, 12.0), TITULAIRE))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getReason()).contains("Omar Tazi", "ILSI", "INF-401");
                });
    }

    @Test
    void aDeactivatedStudentIsReadOnly() {
        Etudiant parti = etudiant(32L, "Alaoui", "Nadia", ilsi);
        parti.setActif(false);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(32L)).thenReturn(Optional.of(parti));

        assertThatThrownBy(() -> service.enregistrer(new NoteRequest(32L, 100L, 12.0, 12.0), TITULAIRE))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("désactivé");
    }

    @Test
    void unknownModuleOrStudentGives404() {
        connecte(admin());
        when(moduleRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.enregistrer(new NoteRequest(30L, 999L, 12.0, 12.0), ADMIN))
                .isInstanceOf(ResourceNotFoundException.class);

        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(etudiantRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.enregistrer(new NoteRequest(999L, 100L, 12.0, 12.0), ADMIN))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void theSheetListsActiveStudentsAndStudentsWhoAlreadyHaveANote() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        Etudiant salma = etudiant(33L, "Amrani", "Salma", ilsi);
        Etudiant parti = etudiant(32L, "Alaoui", "Nadia", ilsi);
        parti.setActif(false);
        Etudiant transfere = etudiant(34L, "Berrada", "Ali", gind);
        Note noteYoussef = new Note(youssef, inf401, 14.0, 15.5, titulaire);
        noteYoussef.setMoyenneModule(14.9);
        connecte(titulaire);
        when(moduleRepository.findById(100L)).thenReturn(Optional.of(inf401));
        when(noteRepository.findAllByModuleId(100L)).thenReturn(List.of(noteYoussef,
                new Note(parti, inf401, 11.0, 12.0, titulaire), new Note(transfere, inf401, 9.0, null, titulaire)));
        when(etudiantRepository.findByFiliereIdAndActifTrue(1L)).thenReturn(List.of(youssef, salma));
        when(etudiantRepository.countByFiliereIdAndActifTrue(1L)).thenReturn(2L);
        when(noteRepository.countNotesCompletes(100L)).thenReturn(1L);

        FeuilleNotesResponse feuille = service.feuille(100L, TITULAIRE);

        assertThat(feuille.module().etudiantsInscrits()).isEqualTo(2);
        assertThat(feuille.module().notesCompletes()).isEqualTo(1);
        assertThat(feuille.module().enseignantNomComplet()).isEqualTo("Salma Bennani");
        assertThat(feuille.lignes()).extracting(LigneNoteResponse::nomComplet)
                .containsExactly("Nadia Alaoui", "Salma Amrani", "Ali Berrada", "Youssef El Idrissi");
        assertThat(feuille.lignes()).extracting(LigneNoteResponse::modifiable)
                .containsExactly(false, true, false, true);
        assertThat(feuille.lignes().get(0).motifLectureSeule()).isEqualTo("Compte désactivé");
        assertThat(feuille.lignes().get(2).motifLectureSeule()).contains("ILSI");
        assertThat(feuille.lignes().get(1).noteId()).isNull();
        assertThat(feuille.lignes().get(3).moyenneModule()).isEqualTo(14.9);
    }

    @Test
    void theTeacherOnlyListsTheirOwnModules() {
        connecte(titulaire);
        when(moduleRepository.findByEnseignantIdOrderByCodeAsc(20L)).thenReturn(List.of(inf401));

        assertThat(service.modulesSaisissables(TITULAIRE)).extracting(ModuleSaisieResponse::code).containsExactly("INF-401");
        verify(moduleRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void deletingIsSubjectToTheSameRules() {
        Etudiant youssef = etudiant(30L, "El Idrissi", "Youssef", ilsi);
        Note note = new Note(youssef, inf401, 14.0, 15.5, titulaire);
        when(noteRepository.findById(7L)).thenReturn(Optional.of(note));

        connecte(enseignant(21L, AUTRE_ENSEIGNANT));
        assertThatThrownBy(() -> service.supprimer(7L, AUTRE_ENSEIGNANT)).isInstanceOf(ResponseStatusException.class);
        verify(noteRepository, never()).delete(any());

        connecte(titulaire);
        service.supprimer(7L, TITULAIRE);
        verify(noteRepository).delete(note);

        when(noteRepository.findById(8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.supprimer(8L, TITULAIRE)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void studentNotesRequireAnExistingStudent() {
        when(etudiantRepository.existsById(999L)).thenReturn(false);
        assertThatThrownBy(() -> service.notesEtudiant(999L)).isInstanceOf(ResourceNotFoundException.class);

        when(etudiantRepository.existsById(30L)).thenReturn(true);
        when(noteRepository.findAllByEtudiantId(30L)).thenReturn(List.of());
        assertThat(service.notesEtudiant(30L)).isEmpty();
    }

    private void connecte(Utilisateur utilisateur) {
        when(utilisateurRepository.findByEmail(utilisateur.getEmail())).thenReturn(Optional.of(utilisateur));
    }

    private static Filiere filiere(Long id, String code) {
        Filiere filiere = new Filiere(code, code, null);
        filiere.setId(id);
        return filiere;
    }

    private static Etudiant etudiant(Long id, String nom, String prenom, Filiere filiere) {
        Etudiant etudiant = new Etudiant(nom, prenom, prenom.toLowerCase() + id + "@smartcampus.ma", "hash",
                "CNE-" + id, null, "INSCRIT", filiere);
        etudiant.setId(id);
        return etudiant;
    }

    private static Enseignant enseignant(Long id, String email) {
        Enseignant enseignant = new Enseignant("Bennani", "Salma", email, "hash", "ENS-" + id, null, null);
        enseignant.setId(id);
        return enseignant;
    }

    private static Utilisateur admin() {
        Utilisateur admin = new Utilisateur("Admin", "Super", ADMIN, "hash", Role.ADMIN, true);
        admin.setId(1L);
        return admin;
    }
}
