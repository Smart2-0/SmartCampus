package com.smartcampus.service;

import com.smartcampus.dto.DashboardStatsResponse;
import com.smartcampus.dto.FiliereDashboardStat;
import com.smartcampus.dto.ModuleDashboardStat;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.DashboardDataRepository;
import com.smartcampus.repository.DashboardEtudiantRepository;
import com.smartcampus.repository.DashboardUtilisateurRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.DashboardModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final UtilisateurRepository utilisateurs;
    private final DashboardEtudiantRepository etudiants;
    private final DashboardUtilisateurRepository comptes;
    private final FiliereRepository filieres;
    private final DashboardModuleRepository modules;
    private final SemestreRepository semestres;
    private final SeanceRepository seances;
    private final DashboardDataRepository donnees;
    private final NoteService noteService;

    public DashboardService(UtilisateurRepository utilisateurs, DashboardEtudiantRepository etudiants,
            DashboardUtilisateurRepository comptes, FiliereRepository filieres, DashboardModuleRepository modules,
            SemestreRepository semestres, SeanceRepository seances, DashboardDataRepository donnees,
            NoteService noteService) {
        this.utilisateurs = utilisateurs; this.etudiants = etudiants; this.comptes = comptes;
        this.filieres = filieres; this.modules = modules; this.semestres = semestres;
        this.seances = seances; this.donnees = donnees; this.noteService = noteService;
    }

    public DashboardStatsResponse getStats(String email) {
        Utilisateur user = utilisateurs.findByEmail(normalize(email))
                .filter(u -> Boolean.TRUE.equals(u.getActif()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte inactif ou introuvable"));
        return switch (user.getRole()) {
            case ADMIN -> adminStats();
            case ENSEIGNANT -> teacherStats(user);
            case ETUDIANT -> studentStats(email);
        };
    }

    private DashboardStatsResponse adminStats() {
        var overview = donnees.globalGradeOverview();
        List<FiliereDashboardStat> byFiliere = donnees.statsParFiliere();
        return new DashboardStatsResponse(Role.ADMIN.name(), etudiants.countByActifTrue(),
                comptes.countByRoleAndActifTrue(Role.ENSEIGNANT), filieres.count(),
                rate(overview.totalDelibere(), overview.admis()), overview.moyenne(), byFiliere,
                null, null, null, null, null, null, null, null, null, null, null, Instant.now());
    }

    private DashboardStatsResponse teacherStats(Utilisateur teacher) {
        Map<Long, Module> taught = new LinkedHashMap<>();
        modules.findAllByEnseignant_IdOrderByCodeAsc(teacher.getId())
                .forEach(module -> taught.putIfAbsent(module.getId(), module));
        seances.findTeacherSessions(teacher.getId(), null).forEach(s -> taught.putIfAbsent(s.getModule().getId(), s.getModule()));
        if (taught.isEmpty()) return new DashboardStatsResponse(Role.ENSEIGNANT.name(), null, null, null,
                null, null, null, 0L, 0L, null, null, List.of(), null, null, null, null, null, null, Instant.now());

        List<Note> grades = donnees.notesCompleteByModules(taught.keySet());
        Set<Long> students = grades.stream().map(n -> n.getEtudiant().getId()).collect(Collectors.toSet());
        List<ModuleDashboardStat> byModule = taught.values().stream().map(module -> {
            List<Note> moduleGrades = grades.stream().filter(n -> n.getModule().getId().equals(module.getId())).toList();
            return new ModuleDashboardStat(module.getId(), module.getCode(), module.getIntitule(),
                    average(moduleGrades), (long) moduleGrades.size(), null);
        }).toList();
        long admitted = grades.stream().filter(n -> n.getStatutDeliberation() == StatutDeliberation.ADMIS).count();
        return new DashboardStatsResponse(Role.ENSEIGNANT.name(), null, null, null, null, null, null,
                (long) taught.size(), (long) students.size(), average(grades), rate((long) grades.size(), admitted),
                byModule, null, null, null, null, null, null, Instant.now());
    }

    private DashboardStatsResponse studentStats(String email) {
        Etudiant student = etudiants.findByEmailIgnoreCase(normalize(email))
                .filter(s -> Boolean.TRUE.equals(s.getActif()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil étudiant introuvable"));
        if (student.getFiliere() == null) return emptyStudentStats();
        Semestre latest = semestres.findAll().stream()
                .filter(s -> s.getFiliere().getId().equals(student.getFiliere().getId()))
                .max(Comparator.comparing(Semestre::getAnneeUniversitaire).thenComparing(Semestre::getCode))
                .orElse(null);
        if (latest == null) return emptyStudentStats();

        List<Module> semesterModules = modules.findAllBySemestre_IdOrderByCodeAsc(latest.getId());
        List<Note> grades = donnees.findByEtudiant_IdAndModule_Semestre_IdAndStatutDeliberationIsNotNull(
                student.getId(), latest.getId());
        Map<Long, Note> byModule = grades.stream().collect(Collectors.toMap(n -> n.getModule().getId(), n -> n, (a,b) -> a));
        List<ModuleDashboardStat> chart = semesterModules.stream().map(module -> {
            Note grade = byModule.get(module.getId());
            return new ModuleDashboardStat(module.getId(), module.getCode(), module.getIntitule(),
                    grade == null ? null : grade.getMoyenneModule(), grade == null ? 0L : 1L,
                    grade == null ? null : grade.getStatutDeliberation());
        }).toList();
        List<Note> complete = new ArrayList<>(byModule.values());
        Double semesterAverage = weightedAverage(complete);
        long passed = complete.stream().filter(n -> n.getStatutDeliberation() == StatutDeliberation.ADMIS).count();
        long total = semesterModules.size();
        return new DashboardStatsResponse(Role.ETUDIANT.name(), null, null, null, null, null, null,
                null, null, null, null, chart, latest.getCode(), semesterAverage,
                noteService.calculerStatut(semesterAverage), passed, total,
                total == 0 ? 0.0 : round(100.0 * passed / total), Instant.now());
    }

    private DashboardStatsResponse emptyStudentStats() {
        return new DashboardStatsResponse(Role.ETUDIANT.name(), null, null, null, null, null, null,
                null, null, null, null, List.of(), null, null, null, 0L, 0L, 0.0, Instant.now());
    }

    private Double weightedAverage(List<Note> grades) {
        BigDecimal weighted = BigDecimal.ZERO; BigDecimal coefficients = BigDecimal.ZERO;
        for (Note grade : grades) {
            if (grade.getMoyenneModule() == null || grade.getModule().getCoefficient() == null
                    || grade.getModule().getCoefficient() <= 0) continue;
            BigDecimal coefficient = BigDecimal.valueOf(grade.getModule().getCoefficient());
            weighted = weighted.add(BigDecimal.valueOf(grade.getMoyenneModule()).multiply(coefficient));
            coefficients = coefficients.add(coefficient);
        }
        return coefficients.signum() == 0 ? null : weighted.divide(coefficients, 2, RoundingMode.HALF_UP).doubleValue();
    }

    private Double average(List<Note> grades) {
        if (grades.isEmpty()) return null;
        return round(grades.stream().mapToDouble(n -> n.getMoyenneModule()).average().orElse(0));
    }

    private Double rate(Long denominator, Long numerator) {
        return denominator == null || denominator == 0 ? null : round(100.0 * numerator / denominator);
    }

    private double round(double value) { return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue(); }
    private String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
