package com.smartcampus.service;

import com.smartcampus.dto.MessageResponse;
import com.smartcampus.dto.PasswordChangeRequest;
import com.smartcampus.dto.PasswordResetRequest;
import com.smartcampus.dto.RoleUpdateRequest;
import com.smartcampus.dto.UserCreateRequest;
import com.smartcampus.dto.UserProfileResponse;
import com.smartcampus.dto.UserStatusUpdateRequest;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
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

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getUsers(Role role) {
        List<Utilisateur> users = role == null
                ? utilisateurRepository.findAll()
                : utilisateurRepository.findAllByRole(role);
        return users.stream().map(this::toProfile).toList();
    }

    public UserProfileResponse createUser(UserCreateRequest request) {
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

    public UserProfileResponse updateRole(Long id, RoleUpdateRequest request) {
        Utilisateur user = findUser(id);
        user.setRole(request.role());
        return toProfile(utilisateurRepository.save(user));
    }

    public UserProfileResponse updateStatus(Long id, UserStatusUpdateRequest request) {
        Utilisateur user = findUser(id);
        user.setActif(request.actif());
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
                user.getActif()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

