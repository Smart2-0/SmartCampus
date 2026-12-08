package com.smartcampus.service;

import com.smartcampus.dto.SemestreRequest;
import com.smartcampus.dto.SemestreResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.entity.Semestre;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SemestreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service metier de gestion des semestres rattaches aux filieres.
 */
@Service
@Transactional(readOnly = true)
public class SemestreService {

    private final SemestreRepository semestreRepository;
    private final FiliereRepository filiereRepository;
    private final ModuleRepository moduleRepository;

    public SemestreService(
            SemestreRepository semestreRepository,
            FiliereRepository filiereRepository,
            ModuleRepository moduleRepository
    ) {
        this.semestreRepository = semestreRepository;
        this.filiereRepository = filiereRepository;
        this.moduleRepository = moduleRepository;
    }

    public List<SemestreResponse> findAll(Long filiereId) {
        List<Semestre> semestres = filiereId != null
                ? semestreRepository.findByFiliereId(filiereId)
                : semestreRepository.findAll();
        return semestres.stream().map(this::toResponse).toList();
    }

    public SemestreResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional
    public SemestreResponse create(SemestreRequest request) {
        Filiere filiere = findFiliereById(request.filiereId());
        String code = request.code().trim().toUpperCase();
        String annee = request.anneeUniversitaire().trim();
        ensureUniqueSemestre(code, annee, filiere.getId(), null);

        Semestre semestre = new Semestre(code, annee, filiere);
        return toResponse(semestreRepository.save(semestre));
    }

    @Transactional
    public SemestreResponse update(Long id, SemestreRequest request) {
        Semestre semestre = findEntityById(id);
        Filiere filiere = findFiliereById(request.filiereId());
        String code = request.code().trim().toUpperCase();
        String annee = request.anneeUniversitaire().trim();
        ensureUniqueSemestre(code, annee, filiere.getId(), id);

        semestre.setCode(code);
        semestre.setAnneeUniversitaire(annee);
        semestre.setFiliere(filiere);
        return toResponse(semestreRepository.save(semestre));
    }

    @Transactional
    public void delete(Long id) {
        Semestre semestre = findEntityById(id);
        if (moduleRepository.existsBySemestreId(id)) {
            throw new ConflictException("Impossible de supprimer le semestre : des modules y sont rattaches");
        }
        semestreRepository.delete(semestre);
    }

    private void ensureUniqueSemestre(String code, String annee, Long filiereId, Long excludeId) {
        boolean exists = excludeId == null
                ? semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereId(code, annee, filiereId)
                : semestreRepository.existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereIdAndIdNot(
                        code, annee, filiereId, excludeId
                );
        if (exists) {
            throw new ConflictException(
                    "Le semestre '" + code + "' (" + annee + ") existe deja pour cette filiere"
            );
        }
    }

    private Semestre findEntityById(Long id) {
        return semestreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Semestre introuvable avec l'id : " + id));
    }

    private Filiere findFiliereById(Long filiereId) {
        return filiereRepository.findById(filiereId)
                .orElseThrow(() -> new ResourceNotFoundException("Filiere introuvable avec l'id : " + filiereId));
    }

    private SemestreResponse toResponse(Semestre semestre) {
        Filiere filiere = semestre.getFiliere();
        return new SemestreResponse(
                semestre.getId(),
                semestre.getCode(),
                semestre.getAnneeUniversitaire(),
                filiere.getId(),
                filiere.getCode(),
                filiere.getIntitule()
        );
    }
}
