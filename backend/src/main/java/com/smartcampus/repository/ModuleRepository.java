package com.smartcampus.repository;

import com.smartcampus.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModuleRepository extends JpaRepository<Module, Long> {

    List<Module> findBySemestreId(Long semestreId);
    List<Module> findBySemestreIdOrderByCodeAsc(Long semestreId);

    List<Module> findBySemestreFiliereId(Long filiereId);

    List<Module> findBySemestreIdAndSemestreFiliereId(Long semestreId, Long filiereId);

    boolean existsBySemestreId(Long semestreId);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    List<Module> findAllByOrderByCodeAsc();

    List<Module> findAllByEnseignant_IdOrderByCodeAsc(Long enseignantId);
}
