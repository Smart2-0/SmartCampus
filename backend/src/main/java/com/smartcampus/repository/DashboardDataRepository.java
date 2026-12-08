package com.smartcampus.repository;

import com.smartcampus.dto.FiliereDashboardStat;
import com.smartcampus.dto.GradeOverview;
import com.smartcampus.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface DashboardDataRepository extends JpaRepository<Note, Long> {
    @Query("""
        select new com.smartcampus.dto.GradeOverview(count(n),
            sum(case when n.statutDeliberation = com.smartcampus.entity.StatutDeliberation.ADMIS then 1L else 0L end),
            avg(n.moyenneModule))
        from Note n where n.statutDeliberation is not null
        """)
    GradeOverview globalGradeOverview();

    @Query("""
        select new com.smartcampus.dto.FiliereDashboardStat(f.id, f.code, f.intitule,
            count(distinct e.id), avg(n.moyenneModule),
            case when count(n) = 0 then null else
                sum(case when n.statutDeliberation = com.smartcampus.entity.StatutDeliberation.ADMIS then 1.0 else 0.0 end)
                * 100.0 / count(n) end)
        from Filiere f
        left join Etudiant e on e.filiere = f and e.actif = true
        left join Note n on n.etudiant = e and n.statutDeliberation is not null
        group by f.id, f.code, f.intitule
        order by f.code
        """)
    List<FiliereDashboardStat> statsParFiliere();

    List<Note> findByEtudiant_IdAndModule_Semestre_IdAndStatutDeliberationIsNotNull(Long etudiantId, Long semestreId);

    @Query("""
        select n from Note n join fetch n.module m join fetch n.etudiant e
        where m.id in :moduleIds and n.statutDeliberation is not null
        """)
    List<Note> notesCompleteByModules(@Param("moduleIds") Collection<Long> moduleIds);
}
