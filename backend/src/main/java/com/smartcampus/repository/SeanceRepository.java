package com.smartcampus.repository;

import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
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

    @Query("""
            select s from Seance s
            join fetch s.module m
            join fetch m.semestre sm
            join fetch sm.filiere f
            join fetch m.enseignant e
            where e.id = :enseignantId
            """)
    List<Seance> findByEnseignantId(@Param("enseignantId") Long enseignantId);

    @Query("""
            select distinct sm from Seance s
            join s.module m
            join m.semestre sm
            join fetch sm.filiere f
            where f.id = :filiereId
            """)
    List<Semestre> findSemestresPlanifiesDeFiliere(@Param("filiereId") Long filiereId);

    boolean existsByModule_Id(Long moduleId);
}
