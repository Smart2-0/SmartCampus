package com.smartcampus.repository;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashboardUtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    long countByRoleAndActifTrue(Role role);
}
