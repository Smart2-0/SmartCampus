package com.smartcampus.service;

import com.smartcampus.dto.AuthResponse;
import com.smartcampus.dto.LoginRequest;
import com.smartcampus.dto.UserProfileResponse;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import com.smartcampus.security.JwtService;
import org.hibernate.Hibernate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Logique metier d'authentification et generation des tokens JWT.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UtilisateurRepository utilisateurRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UtilisateurRepository utilisateurRepository,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.utilisateurRepository = utilisateurRepository;
        this.jwtService = jwtService;
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.motDePasse())
        );

        Utilisateur utilisateur = utilisateurRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Identifiants invalides"));

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Map<String, Object> extraClaims = Map.of(
                "role", utilisateur.getRole().name(),
                "userId", utilisateur.getId()
        );
        String token = jwtService.generateToken(extraClaims, userDetails);

        return new AuthResponse(
                token,
                "Bearer",
                utilisateur.getId(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getRole()
        );
    }

    public UserProfileResponse getCurrentUser(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + email));

        return new UserProfileResponse(
                utilisateur.getId(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getRole(),
                utilisateur.getActif(),
                Hibernate.getClass(utilisateur) == Utilisateur.class
        );
    }
}
