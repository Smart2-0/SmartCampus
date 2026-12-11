package com.smartcampus.repository;

import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * SMAR-11 : recherche (nom, prenom, email, CNE) et filtrage par filiere des etudiants.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class EtudiantRepositoryTest {

    private static final PageRequest PAGE = PageRequest.of(0, 20, Sort.by("nom"));

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private FiliereRepository filiereRepository;

    private Filiere ilsi;
    private Filiere gind;

    @BeforeEach
    void setUp() {
        ilsi = filiereRepository.save(new Filiere("SMAR11-ILSI", "Ingenierie logicielle", null));
        gind = filiereRepository.save(new Filiere("SMAR11-GIND", "Genie industriel", null));
        save("Bennani", "Youssef", "y.bennani@test.ma", "S11-A-001", ilsi, true);
        save("Alaoui", "Soukaina", "s.alaoui@test.ma", "S11-B-002", ilsi, true);
        save("Tazi", "Othmane", "othmane.tazi@test.ma", "S11-C-003", gind, true);
        save("Bennani", "Ancien", "ancien@test.ma", "S11-D-004", gind, false);
    }

    @Test
    void searchMatchesPartialValuesWithoutCaseOnEveryField() {
        assertThat(cnes(etudiantRepository.search("s11-b", null, false, PAGE))).containsExactly("S11-B-002");
        assertThat(cnes(etudiantRepository.search("BENNANI", null, false, PAGE))).containsExactly("S11-A-001");
        assertThat(cnes(etudiantRepository.search("soukai", null, false, PAGE))).containsExactly("S11-B-002");
        assertThat(cnes(etudiantRepository.search("tazi@test", null, false, PAGE))).containsExactly("S11-C-003");
    }

    @Test
    void filterByFiliereAndCombineWithSearch() {
        assertThat(cnes(etudiantRepository.search(null, ilsi.getId(), false, PAGE)))
                .containsExactlyInAnyOrder("S11-A-001", "S11-B-002");
        assertThat(cnes(etudiantRepository.search("othm", ilsi.getId(), false, PAGE))).isEmpty();
        assertThat(cnes(etudiantRepository.search("othm", gind.getId(), false, PAGE))).containsExactly("S11-C-003");
    }

    @Test
    void deactivatedStudentsAreOnlyReturnedOnDemand() {
        assertThat(cnes(etudiantRepository.search("bennani", null, false, PAGE))).containsExactly("S11-A-001");
        assertThat(cnes(etudiantRepository.search("bennani", null, true, PAGE)))
                .containsExactlyInAnyOrder("S11-A-001", "S11-D-004");
    }

    @Test
    void resultsArePaginated() {
        Page<Etudiant> firstPage = etudiantRepository.search("test.ma", null, false, PageRequest.of(0, 2, Sort.by("nom")));

        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getContent().get(0).getNom()).isEqualTo("Alaoui");
    }

    private void save(String nom, String prenom, String email, String cne, Filiere filiere, boolean actif) {
        Etudiant etudiant = new Etudiant(nom, prenom, email, "hash", cne, LocalDate.of(2003, 1, 1), "INSCRIT", filiere);
        etudiant.setActif(actif);
        etudiantRepository.save(etudiant);
    }

    private java.util.List<String> cnes(Page<Etudiant> page) {
        return page.getContent().stream().map(Etudiant::getCne).toList();
    }
}
