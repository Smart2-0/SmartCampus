package com.smartcampus.repository;

import com.smartcampus.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DashboardModuleRepository extends JpaRepository<Module, Long> {
    List<Module> findAllBySemestre_IdOrderByCodeAsc(Long semestreId);
    List<Module> findAllByEnseignant_IdOrderByCodeAsc(Long enseignantId);
}
