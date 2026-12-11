package com.smartcampus.service;

import com.smartcampus.dto.EtudiantCreateRequest;
import com.smartcampus.dto.EtudiantResponse;
import com.smartcampus.dto.EtudiantUpdateRequest;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Filiere;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@Transactional
public class EtudiantService {

    private final EtudiantRepository etudiantRepository;
    private final FiliereRepository filiereRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public EtudiantService(EtudiantRepository etudiantRepository,
                          FiliereRepository filiereRepository,
                          UtilisateurRepository utilisateurRepository,
                          PasswordEncoder passwordEncoder) {
        this.etudiantRepository = etudiantRepository;
        this.filiereRepository = filiereRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<EtudiantResponse> list(String search, Long filiereId, boolean inclureInactifs, Pageable pageable) {
        if (filiereId != null && !filiereRepository.existsById(filiereId)) {
            throw notFound("Filière introuvable");
        }
        String query = search == null || search.isBlank() ? null : search.trim();
        return etudiantRepository.search(query, filiereId, inclureInactifs, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public EtudiantResponse getById(Long id) {
        return toResponse(findStudent(id));
    }

    @Transactional(readOnly = true)
    public boolean isOwner(Long id, String email) {
        return etudiantRepository.findById(id)
                .filter(student -> normalizeEmail(student.getEmail()).equals(normalizeEmail(email)))
                .isPresent();
    }

    public EtudiantResponse create(EtudiantCreateRequest request) {
        String email = normalizeEmail(request.email());
        String cne = normalizeCne(request.cne());
        if (utilisateurRepository.existsByEmail(email)) {
            throw conflict("Cette adresse email est déjà utilisée");
        }
        if (etudiantRepository.existsByCne(cne)) {
            throw conflict("Ce CNE est déjà utilisé");
        }

        Etudiant student = new Etudiant(
                request.nom().trim(), request.prenom().trim(), email,
                passwordEncoder.encode(request.motDePasse()), cne,
                request.dateNaissance(), request.statutAcademique().trim(), findFiliere(request.filiereId())
        );
        return toResponse(etudiantRepository.save(student));
    }

    public EtudiantResponse update(Long id, EtudiantUpdateRequest request) {
        Etudiant student = findStudent(id);
        String email = normalizeEmail(request.email());
        String cne = normalizeCne(request.cne());
        if (utilisateurRepository.existsByEmailAndIdNot(email, id)) {
            throw conflict("Cette adresse email est déjà utilisée");
        }
        if (etudiantRepository.existsByCneAndIdNot(cne, id)) {
            throw conflict("Ce CNE est déjà utilisé");
        }

        student.setNom(request.nom().trim());
        student.setPrenom(request.prenom().trim());
        student.setEmail(email);
        student.setCne(cne);
        student.setDateNaissance(request.dateNaissance());
        student.setStatutAcademique(request.statutAcademique().trim());
        student.setFiliere(findFiliere(request.filiereId()));
        return toResponse(etudiantRepository.save(student));
    }

    public void delete(Long id) {
        Etudiant student = findStudent(id);
        student.setActif(false);
        etudiantRepository.save(student);
    }

    private Etudiant findStudent(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> notFound("Étudiant introuvable"));
    }

    private Filiere findFiliere(Long filiereId) {
        if (filiereId == null) return null;
        return filiereRepository.findById(filiereId)
                .orElseThrow(() -> notFound("Filière introuvable"));
    }

    private EtudiantResponse toResponse(Etudiant student) {
        Filiere filiere = student.getFiliere();
        return new EtudiantResponse(student.getId(), student.getNom(), student.getPrenom(), student.getEmail(),
                student.getCne(), student.getDateNaissance(), student.getStatutAcademique(), student.getActif(),
                filiere == null ? null : filiere.getId(), filiere == null ? null : filiere.getIntitule());
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private String normalizeCne(String cne) { return cne.trim().toUpperCase(Locale.ROOT); }
    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
