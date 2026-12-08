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
            join fetch s.enseignant e
            where e.id = :enseignantId
              and (:semestreId is null or sm.id = :semestreId)
            order by s.jour, s.heureDebut
            """)
    List<Seance> findTeacherSessions(@Param("enseignantId") Long enseignantId,
                                    @Param("semestreId") Long semestreId);

    @Query("""
            select s from Seance s
            join fetch s.module m
            join fetch m.semestre sm
            join fetch s.enseignant e
            where sm.filiere.id = :filiereId and sm.id = :semestreId
            order by s.jour, s.heureDebut
            """)
    List<Seance> findStudentSessions(@Param("filiereId") Long filiereId,
                                    @Param("semestreId") Long semestreId);

    @Query("""
            select s from Seance s
            join fetch s.module m
            join fetch m.semestre sm
            join fetch s.enseignant e
            where sm.id = :semestreId
            order by s.jour, s.heureDebut
            """)
    List<Seance> findSessionsForSemester(@Param("semestreId") Long semestreId);

    @Query("""
            select distinct sm from Seance s
            join s.module m
            join m.semestre sm
            where s.enseignant.id = :enseignantId
            order by sm.anneeUniversitaire desc, sm.code
            """)
    List<Semestre> findTeacherSemesters(@Param("enseignantId") Long enseignantId);

    @Query("""
            select distinct sm from Seance s
            join s.module m
            join m.semestre sm
            where sm.filiere.id = :filiereId
            order by sm.anneeUniversitaire desc, sm.code
            """)
    List<Semestre> findStudentSemesters(@Param("filiereId") Long filiereId);

    boolean existsByEnseignant_IdAndModule_Semestre_Id(Long enseignantId, Long semestreId);
}
