package com.smartcampus.controller;

import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.service.EmploiDuTempsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/emplois-du-temps")
public class EmploiDuTempsController {

    private final EmploiDuTempsService emploiDuTempsService;

    public EmploiDuTempsController(EmploiDuTempsService emploiDuTempsService) {
        this.emploiDuTempsService = emploiDuTempsService;
    }

    @GetMapping("/semestre/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ETUDIANT')")
    public ResponseEntity<List<SeanceResponse>> currentUserSemesterTimetable(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(emploiDuTempsService.timetableForCurrentUser(id, authentication.getName()));
    }

    @GetMapping("/enseignant/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ENSEIGNANT') and @emploiDuTempsService.isTeacherOwner(#p0, authentication.name))")
    public ResponseEntity<List<SeanceResponse>> teacherTimetable(
            @PathVariable Long id,
            @RequestParam(required = false) Long semestreId
    ) {
        return ResponseEntity.ok(emploiDuTempsService.teacherTimetable(id, semestreId));
    }

    @GetMapping("/enseignant/{id}/semestres")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ENSEIGNANT') and @emploiDuTempsService.isTeacherOwner(#p0, authentication.name))")
    public ResponseEntity<List<SemestreOptionResponse>> teacherSemesters(@PathVariable Long id) {
        return ResponseEntity.ok(emploiDuTempsService.teacherSemesters(id));
    }

    @GetMapping("/etudiant/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @emploiDuTempsService.isStudentOwner(#p0, authentication.name))")
    public ResponseEntity<List<SeanceResponse>> studentTimetable(
            @PathVariable Long id,
            @RequestParam Long semestreId
    ) {
        return ResponseEntity.ok(emploiDuTempsService.studentTimetable(id, semestreId));
    }

    @GetMapping("/etudiant/{id}/semestres")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @emploiDuTempsService.isStudentOwner(#p0, authentication.name))")
    public ResponseEntity<List<SemestreOptionResponse>> studentSemesters(@PathVariable Long id) {
        return ResponseEntity.ok(emploiDuTempsService.studentSemesters(id));
    }
}
