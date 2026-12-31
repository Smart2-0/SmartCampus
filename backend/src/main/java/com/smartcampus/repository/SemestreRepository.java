package com.smartcampus.repository;

import com.smartcampus.entity.Semestre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SemestreRepository extends JpaRepository<Semestre, Long> {

    List<Semestre> findByFiliereId(Long filiereId);

    boolean existsByFiliereId(Long filiereId);

    boolean existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereId(
            String code,
            String anneeUniversitaire,
            Long filiereId
    );

    boolean existsByCodeIgnoreCaseAndAnneeUniversitaireAndFiliereIdAndIdNot(
            String code,
            String anneeUniversitaire,
            Long filiereId,
            Long id
    );
}
