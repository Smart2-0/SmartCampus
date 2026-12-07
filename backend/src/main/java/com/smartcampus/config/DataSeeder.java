package com.smartcampus.config;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Insere les 3 comptes de demonstration au demarrage s'ils n'existent pas encore.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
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

    private record SeedAccount(String nom, String prenom, String email, String rawPassword, Role role) {
    }
}
