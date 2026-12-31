package com.smartcampus.repository;

import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class FormationRepositoryTest {

    @Autowired
    private FiliereRepository filiereRepository;

    @Autowired
    private SemestreRepository semestreRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Test
    void filierePersistsAndEnforcesUniqueCode() {
        Filiere filiere = new Filiere();
        filiere.setCode("ILSI");
        filiere.setIntitule("Ingenierie Logicielle et Systemes Intelligents");
        filiere.setDescription("Formation d'ingenieurs en genie logiciel");

        Filiere saved = filiereRepository.saveAndFlush(filiere);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCode()).isEqualTo("ILSI");
        assertThat(saved.getIntitule()).isEqualTo("Ingenierie Logicielle et Systemes Intelligents");
        assertThat(saved.getDescription()).isEqualTo("Formation d'ingenieurs en genie logiciel");
        assertThat(filiereRepository.existsByCodeIgnoreCase("ilsi")).isTrue();
        assertThat(filiereRepository.existsByCodeIgnoreCase("GIIA")).isFalse();
        assertThat(filiereRepository.existsByCodeIgnoreCaseAndIdNot("ilsi", saved.getId())).isFalse();
        assertThat(filiereRepository.existsByCodeIgnoreCaseAndIdNot("ilsi", saved.getId() + 99L)).isTrue();

        Filiere duplicate = new Filiere("ILSI", "Doublon", null);
        assertThatThrownBy(() -> filiereRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void semestreFindByFiliereIdAndEnforcesCompositeUniqueness() {
        Filiere ilsi = filiereRepository.saveAndFlush(new Filiere("ILSI", "Ingenierie Logicielle", "Desc"));
        Filiere giia = filiereRepository.saveAndFlush(new Filiere("GIIA", "Genie Informatique", null));

        Semestre ilsiS7 = new Semestre();
        ilsiS7.setCode("S7");
        ilsiS7.setAnneeUniversitaire("2026-2027");
        ilsiS7.setFiliere(ilsi);
        ilsiS7 = semestreRepository.saveAndFlush(ilsiS7);

        Semestre ilsiS8 = semestreRepository.saveAndFlush(new Semestre("S8", "2026-2027", ilsi));
        Semestre giiaS7 = semestreRepository.saveAndFlush(new Semestre("S7", "2026-2027", giia));

        assertThat(ilsiS7.getId()).isNotNull();
        assertThat(ilsiS7.getCode()).isEqualTo("S7");
        assertThat(ilsiS7.getAnneeUniversitaire()).isEqualTo("2026-2027");
        assertThat(ilsiS7.getFiliere().getId()).isEqualTo(ilsi.getId());

        List<Semestre> ilsiSemestres = semestreRepository.findByFiliereId(ilsi.getId());
        assertThat(ilsiSemestres)
                .extracting(Semestre::getId)
                .containsExactlyInAnyOrder(ilsiS7.getId(), ilsiS8.getId());

        List<Semestre> giiaSemestres = semestreRepository.findByFiliereId(giia.getId());
        assertThat(giiaSemestres)
                .extracting(Semestre::getId)
                .containsExactly(giiaS7.getId());

        assertThat(semestreRepository.findByFiliereId(99999L)).isEmpty();
        assertThat(semestreRepository.existsByFiliereId(ilsi.getId())).isTrue();
        assertThat(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereId("s7", "2026-2027", ilsi.getId()))
                .isTrue();
        assertThat(semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereIdAndIdNot(
                "s7", "2026-2027", ilsi.getId(), ilsiS7.getId()))
                .isFalse();

        Semestre duplicateSameFiliere = new Semestre("S7", "2026-2027", ilsi);
        assertThatThrownBy(() -> semestreRepository.saveAndFlush(duplicateSameFiliere))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void moduleFindBySemestreIdAndEnforcesUniqueCode() {
        Filiere ilsi = filiereRepository.saveAndFlush(new Filiere("ILSI", "Ingenierie Logicielle", null));
        Filiere giia = filiereRepository.saveAndFlush(new Filiere("GIIA", "Genie Informatique", null));
        Semestre ilsiS7 = semestreRepository.saveAndFlush(new Semestre("S7", "2026-2027", ilsi));
        Semestre ilsiS8 = semestreRepository.saveAndFlush(new Semestre("S8", "2026-2027", ilsi));
        Semestre giiaS7 = semestreRepository.saveAndFlush(new Semestre("S7", "2026-2027", giia));

        Module gl = new Module();
        gl.setCode("INF-401");
        gl.setIntitule("Architecture Microservices");
        gl.setCoefficient(2.0);
        gl.setCredits(4);
        gl.setSemestre(ilsiS7);
        gl = moduleRepository.saveAndFlush(gl);

        Module ia = moduleRepository.saveAndFlush(new Module("INF-402", "Intelligence Artificielle", 1.5, 3, ilsiS7));
        Module cloud = moduleRepository.saveAndFlush(new Module("INF-403", "Cloud Computing", 2.0, 4, ilsiS8));
        Module reseaux = moduleRepository.saveAndFlush(new Module("INF-404", "Reseaux Avances", 1.5, 3, giiaS7));

        assertThat(gl.getId()).isNotNull();
        assertThat(gl.getCode()).isEqualTo("INF-401");
        assertThat(gl.getIntitule()).isEqualTo("Architecture Microservices");
        assertThat(gl.getCoefficient()).isEqualTo(2.0);
        assertThat(gl.getCredits()).isEqualTo(4);
        assertThat(gl.getSemestre().getId()).isEqualTo(ilsiS7.getId());

        assertThat(moduleRepository.findBySemestreId(ilsiS7.getId()))
                .extracting(Module::getId)
                .containsExactlyInAnyOrder(gl.getId(), ia.getId());

        assertThat(moduleRepository.findBySemestreFiliereId(ilsi.getId()))
                .extracting(Module::getId)
                .containsExactlyInAnyOrder(gl.getId(), ia.getId(), cloud.getId());

        assertThat(moduleRepository.findBySemestreIdAndSemestreFiliereId(ilsiS7.getId(), ilsi.getId()))
                .extracting(Module::getId)
                .containsExactlyInAnyOrder(gl.getId(), ia.getId());

        assertThat(moduleRepository.findBySemestreId(99999L)).isEmpty();
        assertThat(moduleRepository.existsBySemestreId(giiaS7.getId())).isTrue();
        assertThat(moduleRepository.existsByCodeIgnoreCase("inf-401")).isTrue();
        assertThat(moduleRepository.existsByCodeIgnoreCaseAndIdNot("inf-401", gl.getId())).isFalse();
        assertThat(moduleRepository.existsByCodeIgnoreCaseAndIdNot("inf-401", reseaux.getId())).isTrue();

        Module duplicateCode = new Module("INF-401", "Autre Module", 1.0, 2, ilsiS8);
        assertThatThrownBy(() -> moduleRepository.saveAndFlush(duplicateCode))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
