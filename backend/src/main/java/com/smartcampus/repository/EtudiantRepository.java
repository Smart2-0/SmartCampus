package com.smartcampus.repository;

import com.smartcampus.dto.EffectifFiliereResponse;
import com.smartcampus.entity.Etudiant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    Optional<Etudiant> findByEmail(String email);

    boolean existsByCne(String cne);

    boolean existsByCneAndIdNot(String cne, Long id);

    boolean existsByFiliereId(Long filiereId);

    List<Etudiant> findByFiliereIdAndActifTrue(Long filiereId);

    long countByFiliereIdAndActifTrue(Long filiereId);

    long countByActifTrue();

    long countByActifTrueAndFiliereIsNull();

    /** Effectifs actifs par filiere (SMAR-19), du plus grand au plus petit ; une filiere vide compte 0. */
    @Query("""
            select new com.smartcampus.dto.EffectifFiliereResponse(f.code, count(e))
            from Filiere f
            left join Etudiant e on e.filiere = f and e.actif = true
            group by f.id, f.code
            order by count(e) desc, f.code
            """)
    List<EffectifFiliereResponse> effectifsParFiliere();

    @Query("""
            select e from Etudiant e
            where (:inclureInactifs = true or e.actif = true)
              and (:filiereId is null or e.filiere.id = :filiereId)
              and (:search is null or :search = ''
                   or lower(e.cne) like lower(concat('%', :search, '%'))
                   or lower(e.nom) like lower(concat('%', :search, '%'))
                   or lower(e.prenom) like lower(concat('%', :search, '%'))
                   or lower(e.email) like lower(concat('%', :search, '%')))
            """)
    Page<Etudiant> search(@Param("search") String search,
                          @Param("filiereId") Long filiereId,
                          @Param("inclureInactifs") boolean inclureInactifs,
                          Pageable pageable);
}
