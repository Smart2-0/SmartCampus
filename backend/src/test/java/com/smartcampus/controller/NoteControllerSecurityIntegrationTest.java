package com.smartcampus.controller;

import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NoteControllerSecurityIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private EtudiantRepository etudiantRepository;
    @Autowired private FiliereRepository filiereRepository;
    @Autowired private SemestreRepository semestreRepository;
    @Autowired private ModuleRepository moduleRepository;
    @Autowired private SeanceRepository seanceRepository;

    @Test
    void unauthenticatedRequestToNotesIsRejected() throws Exception {
        mockMvc.perform(get("/api/notes/modules"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCannotUseTeacherModuleListing() throws Exception {
        mockMvc.perform(get("/api/notes/modules"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCannotEnterGradeForUnassignedModule() throws Exception {
        Fixture fixture = fixture("SMAR11-UNASSIGNED");
        String body = """
                {"etudiantId": %d, "moduleId": %d, "noteCC": 10, "noteExamen": 15}
                """.formatted(fixture.student().getId(), fixture.module().getId());

        mockMvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void assignedTeacherCanEnterGradeAndReceivesCalculatedResult() throws Exception {
        Fixture fixture = fixture("SMAR11-ASSIGNED");
        Utilisateur teacher = utilisateurRepository.findByEmail("enseignant@smartcampus.ma").orElseThrow();
        fixture.module().setEnseignant(teacher);
        moduleRepository.save(fixture.module());
        seanceRepository.save(new Seance("LUNDI", LocalTime.of(8, 0), LocalTime.of(10, 0),
                "A101", "CM", fixture.module(), teacher));
        String body = """
                {"etudiantId": %d, "moduleId": %d, "noteCC": 10, "noteExamen": 15}
                """.formatted(fixture.student().getId(), fixture.module().getId());

        mockMvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moyenneModule").value(13.0))
                .andExpect(jsonPath("$.statutDeliberation").value("ADMIS"));
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanReadModuleOptions() throws Exception {
        mockMvc.perform(get("/api/notes/modules"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "smar11-owner@smartcampus.ma", roles = "ETUDIANT")
    void studentCanReadOwnSemesterAverageButNotAnotherStudentsGrades() throws Exception {
        Fixture own = fixture("SMAR11-OWNER");
        Fixture other = fixture("SMAR11-OTHER");

        mockMvc.perform(get("/api/notes/moyennes/etudiant/{studentId}/semestre/{semesterId}",
                        own.student().getId(), own.module().getSemestre().getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semestreCode").value("S1-SMAR11-OWNER"));

        mockMvc.perform(get("/api/notes/etudiant/{studentId}", other.student().getId()))
                .andExpect(status().isForbidden());
    }

    private Fixture fixture(String suffix) {
        Filiere filiere = filiereRepository.save(new Filiere("F-" + suffix, "ILSI " + suffix, null));
        Semestre semester = semestreRepository.save(new Semestre("S1-" + suffix, "2026-2027", filiere));
        Module module = moduleRepository.save(new Module("M-" + suffix, "Mathématiques", 2.0, 4, semester));
        Etudiant student = etudiantRepository.save(new Etudiant("Test", "Student", suffix.toLowerCase() + "@smartcampus.ma",
                "hash", "CNE-" + suffix, LocalDate.of(2003, 5, 14), "INSCRIT", filiere));
        return new Fixture(student, module);
    }

    private record Fixture(Etudiant student, Module module) { }
}
