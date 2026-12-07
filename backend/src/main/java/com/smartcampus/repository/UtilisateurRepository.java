package com.smartcampus.repository;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    int countByRoleAndActifTrueAndIdNot(Role role, Long id);

    List<Utilisateur> findAllByRole(Role role);
}
