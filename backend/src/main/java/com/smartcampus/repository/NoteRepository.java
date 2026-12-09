package com.smartcampus.repository;

import com.smartcampus.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
}
