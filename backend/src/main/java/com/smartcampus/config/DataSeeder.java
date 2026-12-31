package com.smartcampus.config;

import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import com.smartcampus.service.RegleDeliberation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Insere les comptes, formations, dossiers etudiants et notes de demonstration au demarrage
 * de facon idempotente : rien n'est recree si la donnee existe deja.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    static final String DEMO_STUDENT_EMAIL = "etudiant@smartcampus.ma";
    static final String DEMO_TEACHER_EMAIL = "enseignant@smartcampus.ma";
    private static final String DEMO_TEACHER_PASSWORD = "Enseignant@2026";
    private static final List<String> DEMO_TEACHER_MODULES = List.of("INF-401", "INF-402");
    private static final String DEMO_STUDENT_PASSWORD = "Etudiant@2026";

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final PasswordEncoder passwordEncoder;
    private final FiliereRepository filiereRepository;
    private final SemestreRepository semestreRepository;
    private final ModuleRepository moduleRepository;
    private final NoteRepository noteRepository;
    private final RegleDeliberation regleDeliberation;

    public DataSeeder(
            UtilisateurRepository utilisateurRepository,
            EtudiantRepository etudiantRepository,
            EnseignantRepository enseignantRepository,
            PasswordEncoder passwordEncoder,
            FiliereRepository filiereRepository,
            SemestreRepository semestreRepository,
            ModuleRepository moduleRepository,
            NoteRepository noteRepository,
            RegleDeliberation regleDeliberation
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.passwordEncoder = passwordEncoder;
        this.filiereRepository = filiereRepository;
        this.semestreRepository = semestreRepository;
        this.moduleRepository = moduleRepository;
        this.noteRepository = noteRepository;
        this.regleDeliberation = regleDeliberation;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedFormations();
        seedUsers();
        seedEnseignants();
        seedEtudiants();
        seedNotes();
    }

    private void seedUsers() {
        List<SeedAccount> demoAccounts = List.of(
                new SeedAccount("Alami", "Karim", "admin@smartcampus.ma", "Admin@2026", Role.ADMIN)
        );

        for (SeedAccount account : demoAccounts) {
            if (!utilisateurRepository.existsByEmail(account.email())) {
                Utilisateur user = new Utilisateur(
                        account.nom(),
                        account.prenom(),
                        account.email(),
                        passwordEncoder.encode(account.rawPassword()),
                        account.role(),
                        true
                );
                utilisateurRepository.save(user);
                log.info("Compte de demo cree : {} ({})", account.email(), account.role());
            }
        }
    }

    /**
     * L'enseignante de demonstration est un vrai profil {@link Enseignant} ; a sa creation, elle recoit
     * les modules INF-401 et INF-402 s'ils ne sont pas deja affectes.
     */
    private void seedEnseignants() {
        if (utilisateurRepository.existsByEmail(DEMO_TEACHER_EMAIL)) {
            if (enseignantRepository.findByEmail(DEMO_TEACHER_EMAIL).isEmpty()) {
                log.warn("Le compte {} existe sans profil enseignant (base anterieure a SMAR-12) : "
                        + "reinitialisez la base de demo (docker compose down -v).", DEMO_TEACHER_EMAIL);
            }
            return;
        }
        Enseignant enseignant = enseignantRepository.save(new Enseignant(
                "Bennani",
                "Salma",
                DEMO_TEACHER_EMAIL,
                passwordEncoder.encode(DEMO_TEACHER_PASSWORD),
                "ENS-DEMO-001",
                "Genie Logiciel",
                "Professeur Habilite"
        ));
        List<Module> modules = moduleRepository.findAll().stream()
                .filter(module -> DEMO_TEACHER_MODULES.contains(module.getCode()) && module.getEnseignant() == null)
                .toList();
        modules.forEach(module -> module.setEnseignant(enseignant));
        moduleRepository.saveAll(modules);
        log.info("Profil enseignant de demo cree : {} ({} modules affectes)", DEMO_TEACHER_EMAIL, modules.size());
    }

    /**
     * Les etudiants de demonstration sont de vrais dossiers {@link Etudiant} (CNE, filiere) :
     * un simple compte de role ETUDIANT n'aurait ni historique ni notes.
     */
    private void seedEtudiants() {
        Filiere ilsi = filiereRepository.findByCodeIgnoreCase("ILSI").orElse(null);
        Filiere gind = filiereRepository.findByCodeIgnoreCase("GIND").orElse(null);
        List<SeedStudent> demoStudents = List.of(
                new SeedStudent("El Idrissi", "Youssef", DEMO_STUDENT_EMAIL, "DEMO-ETU-001",
                        LocalDate.of(2003, 5, 14), ilsi),
                new SeedStudent("Amrani", "Salma", "etudiant2@smartcampus.ma", "DEMO-ETU-002",
                        LocalDate.of(2003, 9, 2), ilsi),
                new SeedStudent("Tazi", "Omar", "etudiant3@smartcampus.ma", "DEMO-ETU-003",
                        LocalDate.of(2002, 12, 20), gind)
        );

        for (SeedStudent student : demoStudents) {
            if (utilisateurRepository.existsByEmail(student.email()) || etudiantRepository.existsByCne(student.cne())) {
                continue;
            }
            etudiantRepository.save(new Etudiant(
                    student.nom(),
                    student.prenom(),
                    student.email(),
                    passwordEncoder.encode(DEMO_STUDENT_PASSWORD),
                    student.cne(),
                    student.dateNaissance(),
                    "INSCRIT",
                    student.filiere()
            ));
            log.info("Dossier etudiant de demo cree : {} ({})", student.email(), student.cne());
        }
    }

    /**
     * Notes de demonstration de l'etudiant principal : S7 complet (moyenne et decision calculees),
     * S8 incomplet (INF-404 non note, decision en attente).
     */
    private void seedNotes() {
        if (noteRepository.count() > 0) {
            return;
        }
        Etudiant demoStudent = etudiantRepository.findByEmail(DEMO_STUDENT_EMAIL).orElse(null);
        if (demoStudent == null) {
            if (utilisateurRepository.existsByEmail(DEMO_STUDENT_EMAIL)) {
                log.warn("Le compte {} existe sans dossier etudiant (base anterieure a SMAR-10) : "
                        + "reinitialisez la base de demo (docker compose down -v) pour obtenir l'historique de demonstration.",
                        DEMO_STUDENT_EMAIL);
            }
            return;
        }

        Map<String, Module> modulesByCode = moduleRepository.findAll().stream()
                .collect(Collectors.toMap(Module::getCode, Function.identity()));
        List<SeedNote> demoNotes = List.of(
                new SeedNote("INF-401", 14.0, 15.5),
                new SeedNote("INF-402", 11.0, 13.0),
                new SeedNote("INF-403", 9.5, 10.0)
        );

        int created = 0;
        for (SeedNote seed : demoNotes) {
            Module module = modulesByCode.get(seed.moduleCode());
            if (module == null) {
                continue;
            }
            Note note = new Note(demoStudent, module, seed.noteCC(), seed.noteExamen(), null);
            Double moyenne = regleDeliberation.moyenneModule(seed.noteCC(), seed.noteExamen());
            note.setMoyenneModule(moyenne);
            note.setStatutDeliberation(regleDeliberation.statut(moyenne));
            noteRepository.save(note);
            created++;
        }
        log.info("Notes de demo inserees pour {} : {}", DEMO_STUDENT_EMAIL, created);
    }

    private void seedFormations() {
        if (filiereRepository.count() > 0) {
            return;
        }

        Filiere ilsi = filiereRepository.save(new Filiere(
                "ILSI",
                "Ingenierie Logicielle et Systemes Intelligents",
                "Formation d'ingenieurs en genie logiciel, architectures distribuees et IA"
        ));
        filiereRepository.save(new Filiere(
                "GIND",
                "Genie Industriel et Productique",
                "Formation d'ingenieurs en gestion industrielle, qualite et logistique"
        ));

        Semestre s7 = semestreRepository.save(new Semestre("S7", "2026-2027", ilsi));
        Semestre s8 = semestreRepository.save(new Semestre("S8", "2026-2027", ilsi));

        List<Module> modules = List.of(
                new Module("INF-401", "Architecture Microservices", 2.0, 4, s7),
                new Module("INF-402", "Genie Logiciel et Qualite", 2.0, 4, s7),
                new Module("INF-403", "Intelligence Artificielle", 1.5, 3, s8),
                new Module("INF-404", "Securite et Cloud Computing", 1.5, 3, s8)
        );
        moduleRepository.saveAll(modules);
        log.info("Donnees de formation de demo inserees : 2 filieres, 2 semestres, {} modules", modules.size());
    }

    private record SeedAccount(String nom, String prenom, String email, String rawPassword, Role role) {
    }

    private record SeedStudent(String nom, String prenom, String email, String cne,
                               LocalDate dateNaissance, Filiere filiere) {
    }

    private record SeedNote(String moduleCode, Double noteCC, Double noteExamen) {
    }
}
