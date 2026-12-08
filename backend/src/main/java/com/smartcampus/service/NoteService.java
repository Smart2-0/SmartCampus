package com.smartcampus.service;

import com.smartcampus.dto.ModuleOptionResponse;
import com.smartcampus.dto.MoyenneModuleDetail;
import com.smartcampus.dto.MoyenneSemestreResponse;
import com.smartcampus.dto.NoteMutationResult;
import com.smartcampus.dto.NoteRequest;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Note;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service("noteService")
@Transactional
public class NoteService {
    @Value("${smartcampus.grades.cc-weight:0.40}")
    private BigDecimal ccWeight = new BigDecimal("0.40");
    @Value("${smartcampus.grades.exam-weight:0.60}")
    private BigDecimal examWeight = new BigDecimal("0.60");
    private static final BigDecimal ADMISSION_THRESHOLD = new BigDecimal("12.00");
    private static final BigDecimal RESIT_THRESHOLD = new BigDecimal("8.00");

    private final NoteRepository noteRepository;
    private final EtudiantRepository etudiantRepository;
    private final ModuleRepository moduleRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final SeanceRepository seanceRepository;
    private final SemestreRepository semestreRepository;

    public NoteService(NoteRepository noteRepository,
                       EtudiantRepository etudiantRepository,
                       ModuleRepository moduleRepository,
                       UtilisateurRepository utilisateurRepository,
                       SeanceRepository seanceRepository,
                       SemestreRepository semestreRepository) {
        this.noteRepository = noteRepository;
        this.etudiantRepository = etudiantRepository;
        this.moduleRepository = moduleRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.seanceRepository = seanceRepository;
        this.semestreRepository = semestreRepository;
    }

    @Transactional(readOnly = true)
    public List<ModuleOptionResponse> modulesForCurrentUser(String email) {
        Utilisateur currentUser = currentUser(email);
        List<Module> modules;
        if (currentUser.getRole() == Role.ADMIN) {
            modules = moduleRepository.findAllByOrderByCodeAsc();
        } else if (currentUser.getRole() == Role.ENSEIGNANT) {
            Map<Long, Module> distinctModules = new LinkedHashMap<>();
            moduleRepository.findAllByEnseignant_IdOrderByCodeAsc(currentUser.getId()).forEach(module ->
                    distinctModules.putIfAbsent(module.getId(), module));
            seanceRepository.findTeacherSessions(currentUser.getId(), null).stream()
                    .map(Seance::getModule)
                    .forEach(module -> distinctModules.putIfAbsent(module.getId(), module));
            modules = new ArrayList<>(distinctModules.values());
        } else {
            throw forbidden("Seuls les enseignants et les administrateurs peuvent saisir des notes");
        }
        return modules.stream().map(this::toModuleOption).toList();
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> notesByModule(Long moduleId, String email) {
        Utilisateur actor = currentUser(email);
        Module module = findModule(moduleId);
        ensureCanTeach(actor, module);
        return noteRepository.findAllByModuleId(moduleId).stream().map(this::toResponse).toList();
    }

    public NoteMutationResult saveNote(NoteRequest request, String email) {
        validateScores(request.noteCC(), request.noteExamen());
        Utilisateur actor = currentUser(email);
        Etudiant student = findActiveStudent(request.etudiantId());
        Module module = findModule(request.moduleId());
        ensureCanTeach(actor, module);
        ensureStudentBelongsToModule(student, module);

        Note note = noteRepository.findByEtudiant_IdAndModule_Id(student.getId(), module.getId())
                .orElseGet(() -> new Note(student, module, null, null, actor));
        boolean created = note.getId() == null;
        note.setNoteCC(request.noteCC());
        note.setNoteExamen(request.noteExamen());
        note.setSaisiePar(actor);
        recalculate(note);
        return new NoteMutationResult(toResponse(noteRepository.save(note)), created);
    }

    public NoteResponse updateNote(Long noteId, NoteRequest request, String email) {
        validateScores(request.noteCC(), request.noteExamen());
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> notFound("Note introuvable"));
        if (!note.getEtudiant().getId().equals(request.etudiantId())
                || !note.getModule().getId().equals(request.moduleId())) {
            throw badRequest("L'étudiant et le module d'une note existante ne peuvent pas être remplacés");
        }
        Utilisateur actor = currentUser(email);
        ensureCanTeach(actor, note.getModule());
        ensureStudentBelongsToModule(note.getEtudiant(), note.getModule());
        note.setNoteCC(request.noteCC());
        note.setNoteExamen(request.noteExamen());
        note.setSaisiePar(actor);
        recalculate(note);
        return toResponse(noteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> notesByStudent(Long studentId, String email) {
        Utilisateur actor = currentUser(email);
        Etudiant student = findActiveStudent(studentId);
        List<Note> notes = noteRepository.findAllByEtudiantId(studentId);
        if (actor.getRole() == Role.ADMIN) {
            return notes.stream().map(this::toResponse).toList();
        }
        if (actor.getRole() == Role.ETUDIANT) {
            ensureSameUser(actor, student);
            return notes.stream().map(this::toResponse).toList();
        }
        if (actor.getRole() == Role.ENSEIGNANT) {
            List<Note> visibleNotes = notes.stream()
                    .filter(note -> teaches(actor, note.getModule())
                            && sameFiliere(student, note.getModule()))
                    .toList();
            if (visibleNotes.isEmpty()) throw forbidden("Cet étudiant ne fait pas partie de vos modules");
            return visibleNotes.stream().map(this::toResponse).toList();
        }
        throw forbidden("Accès refusé aux notes de cet étudiant");
    }

    @Transactional(readOnly = true)
    public HistoriqueAcademiqueResponse academicHistory(Long studentId, String email) {
        Utilisateur actor = currentUser(email);
        Etudiant student = findActiveStudent(studentId);
        if (actor.getRole() == Role.ETUDIANT) {
            ensureSameUser(actor, student);
        } else if (actor.getRole() != Role.ADMIN) {
            throw forbidden("Seuls l'étudiant concerné et un administrateur peuvent consulter cet historique");
        }

        List<Note> studentNotes = noteRepository.findAllByEtudiantId(studentId);
        Map<Long, List<Note>> notesBySemester = new LinkedHashMap<>();
        studentNotes.forEach(note ->
                notesBySemester.computeIfAbsent(note.getModule().getSemestre().getId(), ignored -> new ArrayList<>())
                        .add(note));

        Map<Long, Semestre> semestersById = new LinkedHashMap<>();
        semestreRepository.findAll().stream()
                .filter(semester -> student.getFiliere() != null
                        && semester.getFiliere().getId().equals(student.getFiliere().getId()))
                .forEach(semester -> semestersById.putIfAbsent(semester.getId(), semester));
        studentNotes.forEach(note -> {
            Semestre semester = note.getModule().getSemestre();
            semestersById.putIfAbsent(semester.getId(), semester);
        });

        List<SemestreHistoriqueResponse> semesters = semestersById.values().stream()
                .sorted((first, second) -> {
                    int yearOrder = first.getAnneeUniversitaire().compareTo(second.getAnneeUniversitaire());
                    if (yearOrder != 0) return yearOrder;
                    int semesterOrder = first.getCode().compareTo(second.getCode());
                    if (semesterOrder != 0) return semesterOrder;
                    return first.getFiliere().getCode().compareTo(second.getFiliere().getCode());
                })
                .map(semester -> {
                    List<Note> notes = notesBySemester.getOrDefault(semester.getId(), List.of());
                    BigDecimal weighted = BigDecimal.ZERO;
                    BigDecimal coefficientTotal = BigDecimal.ZERO;
                    for (Note note : notes) {
                        if (note.getMoyenneModule() == null) continue;
                        BigDecimal coefficient = positiveCoefficient(note.getModule());
                        weighted = weighted.add(BigDecimal.valueOf(note.getMoyenneModule()).multiply(coefficient));
                        coefficientTotal = coefficientTotal.add(coefficient);
                    }
                    Double average = coefficientTotal.signum() == 0 ? null
                            : round(weighted.divide(coefficientTotal, 8, RoundingMode.HALF_UP)).doubleValue();
                    StatutDeliberation status = statusFor(average);
                    return new SemestreHistoriqueResponse(semester.getId(), semester.getCode(),
                            semester.getAnneeUniversitaire(), semester.getFiliere().getCode(),
                            semester.getFiliere().getIntitule(), average,
                            status == null ? null : status.name(),
                            notes.stream().map(this::toResponse).toList());
                }).toList();
        return new HistoriqueAcademiqueResponse(student.getId(), fullName(student), student.getCne(), semesters);
    }

    @Transactional(readOnly = true)
    public List<SemestreOptionResponse> semestersForStudent(Long studentId, String email) {
        Utilisateur actor = currentUser(email);
        Etudiant student = findActiveStudent(studentId);
        if (actor.getRole() == Role.ETUDIANT) ensureSameUser(actor, student);
        else if (actor.getRole() != Role.ADMIN) throw forbidden("Accès refusé aux semestres de cet étudiant");
        if (student.getFiliere() == null) return List.of();
        return semestreRepository.findAll().stream()
                .filter(semestre -> semestre.getFiliere().getId().equals(student.getFiliere().getId()))
                .sorted((first, second) -> first.getCode().compareTo(second.getCode()))
                .map(semestre -> new SemestreOptionResponse(
                        semestre.getId(), semestre.getCode(), semestre.getAnneeUniversitaire()))
                .toList();
    }

    @Transactional(readOnly = true)
    public MoyenneSemestreResponse semesterAverage(Long studentId, Long semestreId, String email) {
        Utilisateur actor = currentUser(email);
        Etudiant student = findActiveStudent(studentId);
        Semestre semester = semestreRepository.findById(semestreId)
                .orElseThrow(() -> notFound("Semestre introuvable"));
        List<Note> notes = noteRepository.findAllByEtudiantIdAndSemestreId(studentId, semestreId);

        if (actor.getRole() == Role.ETUDIANT) {
            ensureSameUser(actor, student);
            if (student.getFiliere() == null || !student.getFiliere().getId().equals(semester.getFiliere().getId())) {
                throw forbidden("Ce semestre ne correspond pas à votre filière");
            }
        } else if (actor.getRole() == Role.ENSEIGNANT) {
            boolean hasAssignedModule = moduleRepository.findAllByEnseignant_IdOrderByCodeAsc(actor.getId()).stream()
                    .anyMatch(module -> module.getSemestre().getId().equals(semestreId)
                            && sameFiliere(student, module));
            hasAssignedModule = hasAssignedModule || seanceRepository.findTeacherSessions(actor.getId(), semestreId).stream()
                    .map(Seance::getModule).anyMatch(module -> sameFiliere(student, module));
            if (!hasAssignedModule) throw forbidden("Cet étudiant ne fait pas partie de vos modules dans ce semestre");
            notes = notes.stream().filter(note -> teaches(actor, note.getModule())).toList();
        } else if (actor.getRole() != Role.ADMIN) {
            throw forbidden("Accès refusé au calcul de moyenne");
        }

        List<MoyenneModuleDetail> details = notes.stream().map(this::toDetail).toList();
        BigDecimal weightedTotal = BigDecimal.ZERO;
        BigDecimal coefficientTotal = BigDecimal.ZERO;
        for (Note note : notes) {
            if (note.getMoyenneModule() == null) continue;
            BigDecimal coefficient = positiveCoefficient(note.getModule());
            weightedTotal = weightedTotal.add(BigDecimal.valueOf(note.getMoyenneModule()).multiply(coefficient));
            coefficientTotal = coefficientTotal.add(coefficient);
        }
        Double average = coefficientTotal.signum() == 0
                ? null
                : round(weightedTotal.divide(coefficientTotal, 8, RoundingMode.HALF_UP)).doubleValue();
        return new MoyenneSemestreResponse(student.getId(), fullName(student), semester.getId(), semester.getCode(),
                average, statusFor(average), details);
    }

    public Double calculerMoyenneModule(Double noteCC, Double noteExamen) {
        validateScores(noteCC, noteExamen);
        if (noteCC == null || noteExamen == null) return null;
        if (ccWeight.add(examWeight).compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalStateException("Les coefficients CC et examen doivent totaliser 1.00");
        }
        BigDecimal average = BigDecimal.valueOf(noteCC).multiply(ccWeight)
                .add(BigDecimal.valueOf(noteExamen).multiply(examWeight));
        return round(average).doubleValue();
    }

    public StatutDeliberation calculerStatut(Double moyenne) {
        return statusFor(moyenne);
    }

    private void recalculate(Note note) {
        Double average = calculerMoyenneModule(note.getNoteCC(), note.getNoteExamen());
        note.setMoyenneModule(average);
        note.setStatutDeliberation(statusFor(average));
    }

    private StatutDeliberation statusFor(Double average) {
        if (average == null) return null;
        BigDecimal value = BigDecimal.valueOf(average);
        if (value.compareTo(ADMISSION_THRESHOLD) >= 0) return StatutDeliberation.ADMIS;
        if (value.compareTo(RESIT_THRESHOLD) >= 0) return StatutDeliberation.RATTRAPAGE;
        return StatutDeliberation.AJOURNE;
    }

    private void validateScores(Double cc, Double exam) {
        if (cc != null && (cc < 0 || cc > 20)) throw badRequest("La note de contrôle continu doit être entre 0 et 20");
        if (exam != null && (exam < 0 || exam > 20)) throw badRequest("La note d'examen doit être entre 0 et 20");
        if (cc == null && exam == null) throw badRequest("Au moins une note doit être renseignée");
    }

    private BigDecimal positiveCoefficient(Module module) {
        if (module.getCoefficient() == null || module.getCoefficient() <= 0) {
            throw badRequest("Le coefficient doit être strictement positif pour calculer la moyenne semestrielle");
        }
        return BigDecimal.valueOf(module.getCoefficient());
    }

    private void ensureCanTeach(Utilisateur actor, Module module) {
        if (actor.getRole() == Role.ADMIN) return;
        if (actor.getRole() != Role.ENSEIGNANT || !teaches(actor, module)) {
            throw forbidden("Vous ne pouvez saisir des notes que pour un module qui vous est affecté");
        }
    }

    private boolean teaches(Utilisateur teacher, Module module) {
        return (module.getEnseignant() != null && module.getEnseignant().getId().equals(teacher.getId()))
                || seanceRepository.findTeacherSessions(teacher.getId(), null).stream()
                .anyMatch(session -> session.getModule().getId().equals(module.getId()));
    }

    private boolean sameFiliere(Etudiant student, Module module) {
        return student.getFiliere() != null && module.getSemestre().getFiliere() != null
                && student.getFiliere().getId().equals(module.getSemestre().getFiliere().getId());
    }

    private void ensureStudentBelongsToModule(Etudiant student, Module module) {
        if (!sameFiliere(student, module)) {
            throw badRequest("L'étudiant n'appartient pas à la filière du module sélectionné");
        }
    }

    private void ensureSameUser(Utilisateur actor, Etudiant student) {
        if (!normalizeEmail(actor.getEmail()).equals(normalizeEmail(student.getEmail()))) {
            throw forbidden("Un étudiant peut uniquement consulter ses propres notes");
        }
    }

    private Utilisateur currentUser(String email) {
        return utilisateurRepository.findByEmail(normalizeEmail(email))
                .filter(user -> Boolean.TRUE.equals(user.getActif()))
                .orElseThrow(() -> forbidden("Compte utilisateur inactif ou introuvable"));
    }

    private Etudiant findActiveStudent(Long studentId) {
        return etudiantRepository.findById(studentId)
                .filter(student -> Boolean.TRUE.equals(student.getActif()))
                .orElseThrow(() -> notFound("Étudiant introuvable"));
    }

    private Module findModule(Long moduleId) {
        return moduleRepository.findById(moduleId).orElseThrow(() -> notFound("Module introuvable"));
    }

    private NoteResponse toResponse(Note note) {
        return new NoteResponse(note.getId(), note.getEtudiant().getId(), fullName(note.getEtudiant()),
                note.getModule().getId(), note.getModule().getCode(), note.getModule().getIntitule(),
                note.getNoteCC(), note.getNoteExamen(), note.getMoyenneModule(), note.getStatutDeliberation(),
                note.getDateSaisie());
    }

    private ModuleOptionResponse toModuleOption(Module module) {
        Semestre semester = module.getSemestre();
        return new ModuleOptionResponse(module.getId(), module.getCode(), module.getIntitule(),
                module.getCoefficient(), module.getCredits(), semester.getId(), semester.getCode(),
                semester.getFiliere().getId(), semester.getFiliere().getIntitule());
    }

    private MoyenneModuleDetail toDetail(Note note) {
        Module module = note.getModule();
        return new MoyenneModuleDetail(module.getId(), module.getCode(), module.getIntitule(),
                module.getCoefficient(), module.getCredits(), note.getNoteCC(), note.getNoteExamen(),
                note.getMoyenneModule(), note.getStatutDeliberation());
    }

    private String fullName(Utilisateur user) { return user.getPrenom() + " " + user.getNom(); }
    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private BigDecimal round(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    private ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private ResponseStatusException forbidden(String message) { return new ResponseStatusException(HttpStatus.FORBIDDEN, message); }
}
