package com.smartcampus.repository;

import com.smartcampus.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModuleRepository extends JpaRepository<Module, Long> {
    List<Module> findAllByOrderByCodeAsc();
}
