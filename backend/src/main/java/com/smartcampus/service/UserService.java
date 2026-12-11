package com.smartcampus.service;

import com.smartcampus.dto.MessageResponse;
import com.smartcampus.dto.PasswordChangeRequest;
import com.smartcampus.dto.PasswordResetRequest;
import com.smartcampus.dto.RoleUpdateRequest;
import com.smartcampus.dto.UserCreateRequest;
import com.smartcampus.dto.UserProfileResponse;
import com.smartcampus.dto.UserStatusUpdateRequest;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

/**
 * Regroupe les règles métier liées aux comptes : création, rôle, état et mots de passe.
 */
@Service
@Transactional
public class UserService {

    static final String PROFIL_METIER_REQUIS = "Les comptes enseignant et étudiant exigent un profil métier : "
            + "créez-les depuis les écrans Enseignants ou Étudiants";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModuleRepository moduleRepository;

    public UserService(UtilisateurRepository utilisateurRepository,
                       PasswordEncoder passwordEncoder,
                       ModuleRepository moduleRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.moduleRepository = moduleRepository;
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getUsers(Role role) {
        List<Utilisateur> users = role == null
                ? utilisateurRepository.findAll()
                : utilisateurRepository.findAllByRole(role);
        return users.stream().map(this::toProfile).toList();
    }

    public UserProfileResponse createUser(UserCreateRequest request) {
        if (request.role() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, PROFIL_METIER_REQUIS);
        }
        String email = normalizeEmail(request.email());
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse email est déjà utilisée");
        }

        Utilisateur user = new Utilisateur(
                request.nom().trim(),
                request.prenom().trim(),
                email,
                passwordEncoder.encode(request.motDePasse()),
                request.role(),
                true
        );
        return toProfile(utilisateurRepository.save(user));
    }

    public UserProfileResponse updateRole(Long id, RoleUpdateRequest request, String actorEmail) {
        Utilisateur user = findUser(id);
        Role requestedRole = request.role();

        if (user.getRole() == requestedRole) {
            return toProfile(user);
        }
        if (sameEmail(user.getEmail(), actorEmail)) {
            throw conflict("Un administrateur ne peut pas retirer son propre rôle");
        }
        if (hasSpecializedProfile(user)) {
            throw conflict("Le rôle est lié au profil métier et ne peut pas être modifié ici");
        }
        // Un compte sans profil metier ne peut devenir qu'administrateur : ENSEIGNANT et ETUDIANT
        // exigent un profil Enseignant / Etudiant (SMAR-12). Un administrateur ne peut donc plus etre retrograde.
        if (requestedRole != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, PROFIL_METIER_REQUIS);
        }

        user.setRole(requestedRole);
        return toProfile(utilisateurRepository.save(user));
    }

    public UserProfileResponse updateStatus(Long id, UserStatusUpdateRequest request, String actorEmail) {
        Utilisateur user = findUser(id);
        boolean willBeActive = Boolean.TRUE.equals(request.actif());

        if (!willBeActive && sameEmail(user.getEmail(), actorEmail)) {
            throw conflict("Un administrateur ne peut pas désactiver son propre compte");
        }
        if (!willBeActive && user.getRole() == Role.ADMIN
                && utilisateurRepository.countByRoleAndActifTrueAndIdNot(Role.ADMIN, id) == 0) {
            throw conflict("Impossible de désactiver le dernier administrateur actif");
        }

        user.setActif(willBeActive);
        if (!willBeActive && Hibernate.unproxy(user) instanceof Enseignant) {
            // Meme regle que la desactivation depuis l'ecran Enseignants : les modules sont liberes.
            moduleRepository.findByEnseignantIdOrderByCodeAsc(id).forEach(module -> module.setEnseignant(null));
        }
        return toProfile(utilisateurRepository.save(user));
    }

    public MessageResponse resetPassword(Long id, PasswordResetRequest request) {
        Utilisateur user = findUser(id);
        user.setMotDePasse(passwordEncoder.encode(request.nouveauMotDePasse()));
        utilisateurRepository.save(user);
        return new MessageResponse("Mot de passe réinitialisé avec succès");
    }

    public MessageResponse changeOwnPassword(String email, PasswordChangeRequest request) {
        Utilisateur user = utilisateurRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        if (!passwordEncoder.matches(request.ancienMotDePasse(), user.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'ancien mot de passe est incorrect");
        }
        if (passwordEncoder.matches(request.nouveauMotDePasse(), user.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau mot de passe doit être différent de l'ancien");
        }

        user.setMotDePasse(passwordEncoder.encode(request.nouveauMotDePasse()));
        utilisateurRepository.save(user);
        return new MessageResponse("Mot de passe modifié avec succès");
    }

    private Utilisateur findUser(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private UserProfileResponse toProfile(Utilisateur user) {
        return new UserProfileResponse(
                user.getId(),
                user.getNom(),
                user.getPrenom(),
                user.getEmail(),
                user.getRole(),
                user.getActif(),
                !hasSpecializedProfile(user) && user.getRole() != Role.ADMIN
        );
    }

    private boolean hasSpecializedProfile(Utilisateur user) {
        return Hibernate.getClass(user) != Utilisateur.class;
    }

    private boolean sameEmail(String first, String second) {
        return normalizeEmail(first).equals(normalizeEmail(second));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
