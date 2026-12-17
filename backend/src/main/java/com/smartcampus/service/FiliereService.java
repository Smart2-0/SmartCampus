package com.smartcampus.service;

import com.smartcampus.dto.FiliereRequest;
import com.smartcampus.dto.FiliereResponse;
import com.smartcampus.entity.Filiere;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.FiliereRepository;
import com.smartcampus.repository.SemestreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service metier de gestion des filieres universitaires.
 */
@Service
@Transactional(readOnly = true)
public class FiliereService {

    private final FiliereRepository filiereRepository;
    private final SemestreRepository semestreRepository;
    private final EtudiantRepository etudiantRepository;

    public FiliereService(FiliereRepository filiereRepository,
                          SemestreRepository semestreRepository,
                          EtudiantRepository etudiantRepository) {
        this.filiereRepository = filiereRepository;
        this.semestreRepository = semestreRepository;
        this.etudiantRepository = etudiantRepository;
    }

    public List<FiliereResponse> findAll() {
        return filiereRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public FiliereResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional
    public FiliereResponse create(FiliereRequest request) {
        String code = normalizeCode(request.code());
        ensureUniqueCode(code, null);

        Filiere filiere = new Filiere(code, request.intitule().trim(), trimOrNull(request.description()));
        return toResponse(filiereRepository.save(filiere));
    }

    @Transactional
    public FiliereResponse update(Long id, FiliereRequest request) {
        Filiere filiere = findEntityById(id);
        String code = normalizeCode(request.code());
        ensureUniqueCode(code, id);

        filiere.setCode(code);
        filiere.setIntitule(request.intitule().trim());
        filiere.setDescription(trimOrNull(request.description()));
        return toResponse(filiereRepository.save(filiere));
    }

    @Transactional
    public void delete(Long id) {
        Filiere filiere = findEntityById(id);
        if (semestreRepository.existsByFiliereId(id)) {
            throw new ConflictException("Impossible de supprimer la filiere : des semestres y sont rattaches");
        }
        if (etudiantRepository.existsByFiliereId(id)) {
            throw new ConflictException("Impossible de supprimer la filiere : des etudiants y sont inscrits");
        }
        filiereRepository.delete(filiere);
    }

    private void ensureUniqueCode(String code, Long excludeId) {
        boolean exists = excludeId == null
                ? filiereRepository.existsByCodeIgnoreCase(code)
                : filiereRepository.existsByCodeIgnoreCaseAndIdNot(code, excludeId);
        if (exists) {
            throw new ConflictException("Une filiere avec le code '" + code + "' existe deja");
        }
    }

    private Filiere findEntityById(Long id) {
        return filiereRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Filiere introuvable avec l'id : " + id));
    }

    private FiliereResponse toResponse(Filiere filiere) {
        return new FiliereResponse(
                filiere.getId(),
                filiere.getCode(),
                filiere.getIntitule(),
                filiere.getDescription()
        );
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
