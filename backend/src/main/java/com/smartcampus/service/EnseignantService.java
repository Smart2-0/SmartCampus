package com.smartcampus.service;

import com.smartcampus.dto.EnseignantCreateRequest;
import com.smartcampus.dto.EnseignantResponse;
import com.smartcampus.dto.EnseignantUpdateRequest;
import com.smartcampus.dto.ModuleAffecteResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Gestion des profils enseignants et de leurs affectations aux modules (SMAR-12 / US-07).
 */
@Service
@Transactional
public class EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ModuleRepository moduleRepository;
    private final PasswordEncoder passwordEncoder;

    public EnseignantService(EnseignantRepository enseignantRepository,
                             UtilisateurRepository utilisateurRepository,
                             ModuleRepository moduleRepository,
                             PasswordEncoder passwordEncoder) {
        this.enseignantRepository = enseignantRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.moduleRepository = moduleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<EnseignantResponse> list() {
        return enseignantRepository.findAllByOrderByNomAscPrenomAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EnseignantResponse get(Long id) {
        return toResponse(findEnseignant(id));
    }

    @Transactional(readOnly = true)
    public List<ModuleAffecteResponse> modules(Long id) {
        findEnseignant(id);
        return modulesAffectes(id);
    }

    @Transactional(readOnly = true)
    public boolean isOwner(Long id, String email) {
        return enseignantRepository.findById(id)
                .filter(enseignant -> normalizeEmail(enseignant.getEmail()).equals(normalizeEmail(email)))
                .isPresent();
    }

    public EnseignantResponse create(EnseignantCreateRequest request) {
        String email = normalizeEmail(request.email());
        String matricule = normalizeMatricule(request.matricule());
        if (utilisateurRepository.existsByEmail(email)) {
            throw conflict("Cette adresse email est déjà utilisée");
        }
        if (enseignantRepository.existsByMatriculeIgnoreCase(matricule)) {
            throw conflict("Ce matricule est déjà utilisé");
        }
        Enseignant enseignant = enseignantRepository.save(new Enseignant(
                request.nom().trim(),
                request.prenom().trim(),
                email,
                passwordEncoder.encode(request.motDePasse()),
                matricule,
                request.specialite().trim(),
                request.grade().trim()
        ));
        if (request.moduleIds() != null) {
            affecter(enseignant, request.moduleIds());
        }
        return toResponse(enseignant);
    }

    public EnseignantResponse update(Long id, EnseignantUpdateRequest request) {
        Enseignant enseignant = findEnseignant(id);
        String email = normalizeEmail(request.email());
        String matricule = normalizeMatricule(request.matricule());
        if (utilisateurRepository.existsByEmailAndIdNot(email, id)) {
            throw conflict("Cette adresse email est déjà utilisée");
        }
        if (enseignantRepository.existsByMatriculeIgnoreCaseAndIdNot(matricule, id)) {
            throw conflict("Ce matricule est déjà utilisé");
        }
        enseignant.setNom(request.nom().trim());
        enseignant.setPrenom(request.prenom().trim());
        enseignant.setEmail(email);
        enseignant.setMatricule(matricule);
        enseignant.setSpecialite(request.specialite().trim());
        enseignant.setGrade(request.grade().trim());
        if (request.moduleIds() != null) {
            affecter(enseignant, request.moduleIds());
        }
        return toResponse(enseignantRepository.save(enseignant));
    }

    public EnseignantResponse affecterModules(Long id, List<Long> moduleIds) {
        Enseignant enseignant = findEnseignant(id);
        affecter(enseignant, moduleIds);
        return toResponse(enseignant);
    }

    /**
     * Desactivation logique : le compte est conserve, ses modules sont liberes pour etre reaffectes.
     */
    public void desactiver(Long id) {
        Enseignant enseignant = findEnseignant(id);
        enseignant.setActif(false);
        libererModules(id);
        enseignantRepository.save(enseignant);
    }

    /**
     * Retire l'enseignant de tous ses modules (desactivation depuis cet ecran ou depuis la gestion des comptes).
     */
    public void libererModules(Long enseignantId) {
        moduleRepository.findByEnseignantIdOrderByCodeAsc(enseignantId).forEach(module -> module.setEnseignant(null));
    }

    private void affecter(Enseignant enseignant, List<Long> moduleIds) {
        Set<Long> demandes = new HashSet<>(moduleIds);
        if (demandes.size() != moduleIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La liste contient des modules en double");
        }
        if (!Boolean.TRUE.equals(enseignant.getActif()) && !demandes.isEmpty()) {
            throw conflict("Impossible d'affecter des modules à un enseignant désactivé");
        }

        List<Module> selection = moduleIds.stream()
                .map(moduleId -> moduleRepository.findById(moduleId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Module introuvable : " + moduleId)))
                .toList();

        List<Module> dejaPris = selection.stream()
                .filter(module -> module.getEnseignant() != null
                        && !module.getEnseignant().getId().equals(enseignant.getId()))
                .toList();
        if (!dejaPris.isEmpty()) {
            String detail = dejaPris.stream()
                    .map(module -> module.getCode() + " (" + module.getEnseignant().getPrenom() + " "
                            + module.getEnseignant().getNom() + ")")
                    .collect(Collectors.joining(", "));
            throw conflict("Module(s) déjà affecté(s) à un autre enseignant : " + detail
                    + ". Retirez d'abord cette affectation.");
        }

        moduleRepository.findByEnseignantIdOrderByCodeAsc(enseignant.getId()).stream()
                .filter(module -> !demandes.contains(module.getId()))
                .forEach(module -> module.setEnseignant(null));
        selection.forEach(module -> module.setEnseignant(enseignant));
        moduleRepository.saveAll(selection);
    }

    private Enseignant findEnseignant(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enseignant introuvable"));
    }

    private List<ModuleAffecteResponse> modulesAffectes(Long enseignantId) {
        return moduleRepository.findByEnseignantIdOrderByCodeAsc(enseignantId).stream()
                .map(module -> {
                    Semestre semestre = module.getSemestre();
                    return new ModuleAffecteResponse(module.getId(), module.getCode(), module.getIntitule(),
                            semestre.getId(), semestre.getCode(),
                            semestre.getFiliere().getId(), semestre.getFiliere().getCode());
                })
                .toList();
    }

    private EnseignantResponse toResponse(Enseignant enseignant) {
        return new EnseignantResponse(
                enseignant.getId(),
                enseignant.getNom(),
                enseignant.getPrenom(),
                enseignant.getEmail(),
                enseignant.getMatricule(),
                enseignant.getSpecialite(),
                enseignant.getGrade(),
                enseignant.getActif(),
                modulesAffectes(enseignant.getId())
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeMatricule(String matricule) {
        return matricule.trim().toUpperCase(Locale.ROOT);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
