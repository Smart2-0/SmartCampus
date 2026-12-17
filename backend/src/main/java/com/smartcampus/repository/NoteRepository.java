package com.smartcampus.repository;

import com.smartcampus.entity.Note;
import com.smartcampus.entity.StatutDeliberation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            join fetch n.module m
            join fetch m.semestre s
            join fetch s.filiere f
            where e.id = :etudiantId
            order by s.code, m.code
            """)
    List<Note> findAllByEtudiantId(@Param("etudiantId") Long etudiantId);

    boolean existsByModule_Id(Long moduleId);

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            left join fetch e.filiere
            left join fetch n.saisiePar
            where n.module.id = :moduleId
            """)
    List<Note> findAllByModuleId(@Param("moduleId") Long moduleId);

    Optional<Note> findByEtudiant_IdAndModule_Id(Long etudiantId, Long moduleId);

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            left join fetch e.filiere
            join fetch n.module m
            where m.semestre.id = :semestreId
            """)
    List<Note> findAllBySemestreId(@Param("semestreId") Long semestreId);

    // --- Indicateurs du tableau de bord (SMAR-19), calcules en base ---

    long countByMoyenneModuleIsNotNull();

    long countByStatutDeliberation(StatutDeliberation statutDeliberation);

    @Query("select avg(n.moyenneModule) from Note n where n.moyenneModule is not null")
    Double moyenneGenerale();

    @Query("select avg(n.moyenneModule) from Note n where n.module.id = :moduleId and n.moyenneModule is not null")
    Double moyenneDuModule(@Param("moduleId") Long moduleId);

    @Query("""
            select avg(n.moyenneModule) from Note n
            where n.module.enseignant.id = :enseignantId and n.moyenneModule is not null
            """)
    Double moyenneDesModulesDe(@Param("enseignantId") Long enseignantId);

    /** Notes completes (CC et examen) des etudiants actifs inscrits dans la filiere du module. */
    @Query("""
            select count(n) from Note n
            where n.module.id = :moduleId
              and n.moyenneModule is not null
              and n.etudiant.actif = true
              and n.etudiant.filiere.id = n.module.semestre.filiere.id
            """)
    long countNotesCompletes(@Param("moduleId") Long moduleId);
}
