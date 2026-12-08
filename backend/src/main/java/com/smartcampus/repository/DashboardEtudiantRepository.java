package com.smartcampus.repository;

import com.smartcampus.entity.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DashboardEtudiantRepository extends JpaRepository<Etudiant, Long> {
    Optional<Etudiant> findByEmailIgnoreCase(String email);
    long countByActifTrue();
}
