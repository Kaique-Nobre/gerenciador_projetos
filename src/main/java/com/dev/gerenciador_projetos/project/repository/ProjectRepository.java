package com.dev.gerenciador_projetos.project.repository;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
import com.dev.gerenciador_projetos.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    boolean existsByNameAndUser(String name, User user);

    Optional<Project> findByIdAndUser(UUID id, User user);

    List<Project> findAllByUser(User user);

    boolean existsByNameAndUserAndIdNot(String name, User user, UUID id);



}
