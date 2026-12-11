package com.smartcampus.service;

import com.smartcampus.dto.ModuleRequest;
import com.smartcampus.dto.ModuleResponse;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.NoteRepository;
import com.smartcampus.repository.SemestreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service metier de gestion des modules pedagogiques.
 */
@Service
@Transactional(readOnly = true)
public class ModuleService {

    private final ModuleRepository moduleRepository;
    private final SemestreRepository semestreRepository;
    private final NoteRepository noteRepository;

    public ModuleService(ModuleRepository moduleRepository,
                         SemestreRepository semestreRepository,
                         NoteRepository noteRepository) {
        this.moduleRepository = moduleRepository;
        this.semestreRepository = semestreRepository;
        this.noteRepository = noteRepository;
    }

    public List<ModuleResponse> findAll(Long semestreId, Long filiereId) {
        List<Module> modules;
        if (semestreId != null && filiereId != null) {
            modules = moduleRepository.findBySemestreIdAndSemestreFiliereId(semestreId, filiereId);
        } else if (semestreId != null) {
            modules = moduleRepository.findBySemestreId(semestreId);
        } else if (filiereId != null) {
            modules = moduleRepository.findBySemestreFiliereId(filiereId);
        } else {
            modules = moduleRepository.findAll();
        }
        return modules.stream().map(this::toResponse).toList();
    }

    public ModuleResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional
    public ModuleResponse create(ModuleRequest request) {
        String code = normalizeCode(request.code());
        ensureUniqueCode(code, null);

        Semestre semestre = findSemestreById(request.semestreId());
        Module module = new Module(
                code,
                request.intitule().trim(),
                request.coefficient(),
                request.credits(),
                semestre
        );
        return toResponse(moduleRepository.save(module));
    }

    @Transactional
    public ModuleResponse update(Long id, ModuleRequest request) {
        Module module = findEntityById(id);
        String code = normalizeCode(request.code());
        ensureUniqueCode(code, id);

        Semestre semestre = findSemestreById(request.semestreId());
        module.setCode(code);
        module.setIntitule(request.intitule().trim());
        module.setCoefficient(request.coefficient());
        module.setCredits(request.credits());
        module.setSemestre(semestre);
        return toResponse(moduleRepository.save(module));
    }

    @Transactional
    public void delete(Long id) {
        Module module = findEntityById(id);
        if (noteRepository.existsByModule_Id(id)) {
            throw new ConflictException("Impossible de supprimer le module : des notes y sont enregistrees");
        }
        moduleRepository.delete(module);
    }

    private void ensureUniqueCode(String code, Long excludeId) {
        boolean exists = excludeId == null
                ? moduleRepository.existsByCodeIgnoreCase(code)
                : moduleRepository.existsByCodeIgnoreCaseAndIdNot(code, excludeId);
        if (exists) {
            throw new ConflictException("Un module avec le code '" + code + "' existe deja");
        }
    }

    private Module findEntityById(Long id) {
        return moduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Module introuvable avec l'id : " + id));
    }

    private Semestre findSemestreById(Long semestreId) {
        return semestreRepository.findById(semestreId)
                .orElseThrow(() -> new ResourceNotFoundException("Semestre introuvable avec l'id : " + semestreId));
    }

    private ModuleResponse toResponse(Module module) {
        Semestre semestre = module.getSemestre();
        return new ModuleResponse(
                module.getId(),
                module.getCode(),
                module.getIntitule(),
                module.getCoefficient(),
                module.getCredits(),
                semestre.getId(),
                semestre.getCode(),
                semestre.getFiliere().getId(),
                semestre.getFiliere().getCode()
        );
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }
}
