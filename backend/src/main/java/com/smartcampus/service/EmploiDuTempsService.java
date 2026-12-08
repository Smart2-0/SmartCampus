package com.smartcampus.service;

import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import com.smartcampus.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service("emploiDuTempsService")
@Transactional(readOnly = true)
public class EmploiDuTempsService {

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final SeanceRepository seanceRepository;
    private final SemestreRepository semestreRepository;

    public EmploiDuTempsService(UtilisateurRepository utilisateurRepository,
                                EtudiantRepository etudiantRepository,
                                SeanceRepository seanceRepository,
                                SemestreRepository semestreRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.seanceRepository = seanceRepository;
        this.semestreRepository = semestreRepository;
    }

    public boolean isTeacherOwner(Long teacherId, String email) {
        return utilisateurRepository.findByEmail(normalizeEmail(email))
                .filter(user -> user.getId().equals(teacherId)
                        && user.getRole() == Role.ENSEIGNANT
                        && Boolean.TRUE.equals(user.getActif()))
                .isPresent();
    }

    public boolean isStudentOwner(Long studentId, String email) {
        return etudiantRepository.findById(studentId)
                .filter(student -> normalizeEmail(student.getEmail()).equals(normalizeEmail(email))
                        && Boolean.TRUE.equals(student.getActif()))
                .isPresent();
    }

    public List<SemestreOptionResponse> teacherSemesters(Long teacherId) {
        ensureTeacherExists(teacherId);
        return seanceRepository.findTeacherSemesters(teacherId).stream().map(this::toOption).toList();
    }

    public List<SemestreOptionResponse> studentSemesters(Long studentId) {
        Etudiant student = findStudent(studentId);
        if (student.getFiliere() == null) return List.of();
        return seanceRepository.findStudentSemesters(student.getFiliere().getId())
                .stream().map(this::toOption).toList();
    }

    public List<SeanceResponse> teacherTimetable(Long teacherId, Long semestreId) {
        ensureTeacherExists(teacherId);
        if (semestreId != null && !seanceRepository.existsByEnseignant_IdAndModule_Semestre_Id(teacherId, semestreId)) {
            throw notFound("Aucune séance trouvée pour cet enseignant dans ce semestre");
        }
        return seanceRepository.findTeacherSessions(teacherId, semestreId).stream()
                .map(this::toResponse).toList();
    }

    public List<SeanceResponse> studentTimetable(Long studentId, Long semestreId) {
        Etudiant student = findStudent(studentId);
        if (student.getFiliere() == null) throw notFound("Aucune filière n'est affectée à cet étudiant");
        Semestre semestre = semestreRepository.findById(semestreId)
                .filter(candidate -> candidate.getFiliere().getId().equals(student.getFiliere().getId()))
                .orElseThrow(() -> notFound("Semestre introuvable pour la filière de cet étudiant"));
        return seanceRepository.findStudentSessions(student.getFiliere().getId(), semestre.getId())
                .stream().map(this::toResponse).toList();
    }

    public List<SeanceResponse> timetableForCurrentUser(Long semestreId, String email) {
        Utilisateur currentUser = utilisateurRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> notFound("Utilisateur introuvable"));
        if (!Boolean.TRUE.equals(currentUser.getActif())) {
            throw notFound("Utilisateur introuvable");
        }
        if (currentUser.getRole() == Role.ENSEIGNANT) {
            return teacherTimetable(currentUser.getId(), semestreId);
        }
        if (currentUser.getRole() == Role.ETUDIANT) {
            Etudiant student = etudiantRepository.findByEmail(normalizeEmail(email))
                    .orElseThrow(() -> notFound("Profil étudiant introuvable"));
            return studentTimetable(student.getId(), semestreId);
        }
        return seanceRepository.findSessionsForSemester(semestreId).stream().map(this::toResponse).toList();
    }

    private Utilisateur ensureTeacherExists(Long teacherId) {
        Utilisateur teacher = utilisateurRepository.findById(teacherId)
                .orElseThrow(() -> notFound("Enseignant introuvable"));
        if (teacher.getRole() != Role.ENSEIGNANT || !Boolean.TRUE.equals(teacher.getActif())) {
            throw notFound("Enseignant introuvable");
        }
        return teacher;
    }

    private Etudiant findStudent(Long studentId) {
        return etudiantRepository.findById(studentId)
                .filter(student -> Boolean.TRUE.equals(student.getActif()))
                .orElseThrow(() -> notFound("Étudiant introuvable"));
    }

    private SemestreOptionResponse toOption(Semestre semestre) {
        return new SemestreOptionResponse(semestre.getId(), semestre.getCode(), semestre.getAnneeUniversitaire());
    }

    private SeanceResponse toResponse(Seance seance) {
        Semestre semestre = seance.getModule().getSemestre();
        Utilisateur teacher = seance.getEnseignant();
        return new SeanceResponse(seance.getId(), seance.getJour(), seance.getHeureDebut(), seance.getHeureFin(),
                seance.getSalle(), seance.getTypeSeance(), seance.getModule().getCode(),
                seance.getModule().getIntitule(), teacher.getId(), teacher.getNom(), teacher.getPrenom(),
                semestre.getId(), semestre.getCode());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
