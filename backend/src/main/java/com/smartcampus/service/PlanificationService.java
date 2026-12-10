package com.smartcampus.service;

import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class PlanificationService {
    private static final List<String> DAYS = List.of("LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI");
    private static final List<LocalTime[]> SLOTS = List.of(
            new LocalTime[]{LocalTime.of(8, 0), LocalTime.of(10, 0)},
            new LocalTime[]{LocalTime.of(10, 0), LocalTime.of(12, 0)},
            new LocalTime[]{LocalTime.of(14, 0), LocalTime.of(16, 0)},
            new LocalTime[]{LocalTime.of(16, 0), LocalTime.of(18, 0)}
    );
    private static final List<String> ROOMS = List.of("A101", "A102", "B201");

    private final ModuleRepository moduleRepository;
    private final SemestreRepository semestreRepository;
    private final SeanceRepository seanceRepository;
    private final UtilisateurRepository userRepository;

    public PlanificationService(ModuleRepository moduleRepository, SemestreRepository semestreRepository,
                                SeanceRepository seanceRepository, UtilisateurRepository userRepository) {
        this.moduleRepository = moduleRepository;
        this.semestreRepository = semestreRepository;
        this.seanceRepository = seanceRepository;
        this.userRepository = userRepository;
    }

    public List<SeanceResponse> generate(Long semesterId) {
        Semestre semester = semestreRepository.findById(semesterId)
                .orElseThrow(() -> notFound("Semestre introuvable"));
        List<Seance> allSessions = new ArrayList<>(seanceRepository.findAll());
        List<Seance> created = new ArrayList<>();
        for (Module module : moduleRepository.findBySemestreIdOrderByCodeAsc(semester.getId())) {
            if (allSessions.stream().anyMatch(session -> session.getModule().getId().equals(module.getId()))) continue;
            Utilisateur teacher = module.getEnseignant();
            if (teacher == null || teacher.getRole() != Role.ENSEIGNANT || !Boolean.TRUE.equals(teacher.getActif())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Affectez un enseignant actif au module " + module.getCode() + " avant la génération");
            }
            Seance chosen = findSlot(module, teacher, allSessions);
            if (chosen == null) throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Aucun créneau disponible pour le module " + module.getCode());
            allSessions.add(chosen);
            created.add(chosen);
        }
        if (!created.isEmpty()) seanceRepository.saveAll(created);
        return created.stream().map(this::response).toList();
    }

    public SeanceResponse create(SeanceRequest request) {
        Module module = findModule(request.moduleId());
        Utilisateur teacher = findTeacher(request.enseignantId());
        ensureAssignedTeacher(module, teacher);
        Seance session = new Seance(normalizeDay(request.jour()), request.heureDebut(), request.heureFin(),
                request.salle().trim(), request.typeSeance().trim(), module, teacher);
        ensureValid(session, null);
        return response(seanceRepository.save(session));
    }

    public SeanceResponse replace(Long id, SeanceRequest request) {
        Seance current = seanceRepository.findById(id).orElseThrow(() -> notFound("Séance introuvable"));
        Module module = findModule(request.moduleId());
        Utilisateur teacher = findTeacher(request.enseignantId());
        ensureAssignedTeacher(module, teacher);
        Seance replacement = new Seance(normalizeDay(request.jour()), request.heureDebut(), request.heureFin(),
                request.salle().trim(), request.typeSeance().trim(), module, teacher);
        ensureValid(replacement, id);
        seanceRepository.delete(current);
        return response(seanceRepository.save(replacement));
    }

    public void delete(Long id) {
        Seance current = seanceRepository.findById(id).orElseThrow(() -> notFound("Séance introuvable"));
        seanceRepository.delete(current);
    }

    private Seance findSlot(Module module, Utilisateur teacher, List<Seance> existing) {
        for (String day : DAYS) for (LocalTime[] slot : SLOTS) for (String room : ROOMS) {
            Seance candidate = new Seance(day, slot[0], slot[1], room, "COURS", module, teacher);
            if (!conflicts(candidate, existing)) return candidate;
        }
        return null;
    }

    private void ensureValid(Seance candidate, Long excludedId) {
        if (!candidate.getHeureDebut().isBefore(candidate.getHeureFin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'heure de début doit précéder l'heure de fin");
        }
        List<Seance> otherSessions = seanceRepository.findAll().stream()
                .filter(existing -> excludedId == null || !existing.getId().equals(excludedId)).toList();
        if (conflicts(candidate, otherSessions)) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Conflit détecté : salle, enseignant ou filière déjà occupé sur ce créneau");
    }

    private boolean conflicts(Seance candidate, List<Seance> existingSessions) {
        return existingSessions.stream().anyMatch(existing -> existing.getJour().equalsIgnoreCase(candidate.getJour())
                && existing.getHeureDebut().isBefore(candidate.getHeureFin())
                && existing.getHeureFin().isAfter(candidate.getHeureDebut())
                && (existing.getSalle().equalsIgnoreCase(candidate.getSalle())
                    || existing.getEnseignant().getId().equals(candidate.getEnseignant().getId())
                    || existing.getModule().getSemestre().getFiliere().getId()
                       .equals(candidate.getModule().getSemestre().getFiliere().getId())));
    }

    private Module findModule(Long id) {
        return moduleRepository.findById(id).orElseThrow(() -> notFound("Module introuvable"));
    }

    private Utilisateur findTeacher(Long id) {
        Utilisateur teacher = userRepository.findById(id).orElseThrow(() -> notFound("Enseignant introuvable"));
        if (teacher.getRole() != Role.ENSEIGNANT || !Boolean.TRUE.equals(teacher.getActif())) {
            throw notFound("Enseignant introuvable");
        }
        return teacher;
    }

    private void ensureAssignedTeacher(Module module, Utilisateur teacher) {
        if (module.getEnseignant() == null || !module.getEnseignant().getId().equals(teacher.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'enseignant choisi doit être affecté au module avant la planification");
        }
    }

    private String normalizeDay(String day) {
        String result = day.trim().toUpperCase(Locale.ROOT);
        if (!Set.copyOf(DAYS).contains(result)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jour non valide : choisissez lundi à vendredi");
        }
        return result;
    }

    private SeanceResponse response(Seance session) {
        Semestre semester = session.getModule().getSemestre();
        Utilisateur teacher = session.getEnseignant();
        return new SeanceResponse(session.getId(), session.getJour(), session.getHeureDebut(), session.getHeureFin(),
                session.getSalle(), session.getTypeSeance(), session.getModule().getCode(),
                session.getModule().getIntitule(), teacher.getId(), teacher.getNom(), teacher.getPrenom(),
                semester.getId(), semester.getCode());
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
