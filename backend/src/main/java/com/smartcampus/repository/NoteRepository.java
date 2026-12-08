package com.smartcampus.repository;

import com.smartcampus.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {
    Optional<Note> findByEtudiant_IdAndModule_Id(Long etudiantId, Long moduleId);

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            join fetch n.module m
            join fetch m.semestre s
            where m.id = :moduleId
            order by e.nom, e.prenom
            """)
    List<Note> findAllByModuleId(@Param("moduleId") Long moduleId);

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            join fetch n.module m
            join fetch m.semestre s
            where e.id = :etudiantId
            order by s.code, m.code
            """)
    List<Note> findAllByEtudiantId(@Param("etudiantId") Long etudiantId);

    @Query("""
            select n from Note n
            join fetch n.etudiant e
            join fetch n.module m
            join fetch m.semestre s
            where e.id = :etudiantId and s.id = :semestreId
            order by m.code
            """)
    List<Note> findAllByEtudiantIdAndSemestreId(@Param("etudiantId") Long etudiantId,
                                               @Param("semestreId") Long semestreId);
}
