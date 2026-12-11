package com.smartcampus.repository;

import com.smartcampus.entity.Seance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeanceRepository extends JpaRepository<Seance, Long> {

    @Query("""
            select s from Seance s
            join fetch s.module m
            join fetch m.semestre sm
            join fetch sm.filiere f
            left join fetch m.enseignant e
            where sm.id = :semestreId
            """)
    List<Seance> findBySemestreId(@Param("semestreId") Long semestreId);

    /**
     * Toutes les seances d'une annee universitaire : base de la detection de conflits,
     * affinee ensuite par periode (semestres impairs / pairs).
     */
    @Query("""
            select s from Seance s
            join fetch s.module m
            join fetch m.semestre sm
            join fetch sm.filiere f
            left join fetch m.enseignant e
            where sm.anneeUniversitaire = :anneeUniversitaire
            """)
    List<Seance> findByAnneeUniversitaire(@Param("anneeUniversitaire") String anneeUniversitaire);

    boolean existsByModule_Id(Long moduleId);
}
