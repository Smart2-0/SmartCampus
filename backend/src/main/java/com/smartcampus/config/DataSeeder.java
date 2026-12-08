package com.smartcampus.config;

import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Insere les comptes et donnees de formation de demonstration au demarrage de facon idempotente.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final FiliereRepository filiereRepository;
    private final SemestreRepository semestreRepository;
    private final ModuleRepository moduleRepository;

    public DataSeeder(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            FiliereRepository filiereRepository,
            SemestreRepository semestreRepository,
            ModuleRepository moduleRepository
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.filiereRepository = filiereRepository;
        this.semestreRepository = semestreRepository;
        this.moduleRepository = moduleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedFormations();
    }

    private void seedUsers() {
        List<SeedAccount> demoAccounts = List.of(
                new SeedAccount("Alami", "Karim", "admin@smartcampus.ma", "Admin@2026", Role.ADMIN),
                new SeedAccount("Bennani", "Salma", "enseignant@smartcampus.ma", "Enseignant@2026", Role.ENSEIGNANT),
                new SeedAccount("El Idrissi", "Youssef", "etudiant@smartcampus.ma", "Etudiant@2026", Role.ETUDIANT)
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
}
