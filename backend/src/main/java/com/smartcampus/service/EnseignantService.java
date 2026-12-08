package com.smartcampus.service;

import com.smartcampus.dto.EnseignantCreateRequest;
import com.smartcampus.dto.EnseignantRequest;
import com.smartcampus.dto.EnseignantResponse;
import com.smartcampus.dto.ModuleAssignmentRequest;
import com.smartcampus.dto.ModuleOptionResponse;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class EnseignantService {
    private final UtilisateurRepository users;
    private final ModuleRepository modules;
    private final PasswordEncoder passwordEncoder;

    public EnseignantService(UtilisateurRepository users, ModuleRepository modules, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.modules = modules;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<EnseignantResponse> list() {
        return users.findAllByRole(Role.ENSEIGNANT).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public EnseignantResponse get(Long id) { return response(findTeacher(id)); }

    public EnseignantResponse create(EnseignantCreateRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) throw conflict("Cette adresse email est déjà utilisée");
        Utilisateur teacher = new Utilisateur(request.nom().trim(), request.prenom().trim(), email,
                passwordEncoder.encode(request.motDePasse()), Role.ENSEIGNANT, true);
        return response(users.save(teacher));
    }

    public EnseignantResponse update(Long id, EnseignantRequest request) {
        Utilisateur teacher = findTeacher(id);
        String email = normalizeEmail(request.email());
        if (users.existsByEmailAndIdNot(email, id)) throw conflict("Cette adresse email est déjà utilisée");
        teacher.setNom(request.nom().trim());
        teacher.setPrenom(request.prenom().trim());
        teacher.setEmail(email);
        return response(users.save(teacher));
    }

    public void deactivate(Long id) {
        Utilisateur teacher = findTeacher(id);
        teacher.setActif(false);
        users.save(teacher);
    }

    public EnseignantResponse assignModules(Long teacherId, ModuleAssignmentRequest request) {
        Utilisateur teacher = findTeacher(teacherId);
        if (request.moduleIds().stream().distinct().count() != request.moduleIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La liste contient des modules en double");
        }
        List<Module> teacherModules = modules.findAllByEnseignant_IdOrderByCodeAsc(teacherId);
        teacherModules.forEach(module -> module.setEnseignant(null));
        List<Module> selected = request.moduleIds().stream().map(moduleId -> modules.findById(moduleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Module introuvable : " + moduleId))).toList();
        selected.forEach(module -> module.setEnseignant(teacher));
        modules.saveAll(selected);
        return response(teacher);
    }

    private Utilisateur findTeacher(Long id) {
        Utilisateur teacher = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enseignant introuvable"));
        if (teacher.getRole() != Role.ENSEIGNANT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enseignant introuvable");
        }
        return teacher;
    }

    private EnseignantResponse response(Utilisateur teacher) {
        List<ModuleOptionResponse> assigned = modules.findAllByEnseignant_IdOrderByCodeAsc(teacher.getId()).stream()
                .map(module -> {
                    var semester = module.getSemestre();
                    var filiere = semester.getFiliere();
                    return new ModuleOptionResponse(module.getId(), module.getCode(), module.getIntitule(),
                            module.getCoefficient(), module.getCredits(), semester.getId(), semester.getCode(),
                            filiere.getId(), filiere.getIntitule());
                }).toList();
        return new EnseignantResponse(teacher.getId(), teacher.getNom(), teacher.getPrenom(), teacher.getEmail(),
                teacher.getActif(), assigned);
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
