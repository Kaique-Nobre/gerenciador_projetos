package com.dev.gerenciador_projetos.project.repository;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    boolean existsByNameAndUser(String name, User user);
}
