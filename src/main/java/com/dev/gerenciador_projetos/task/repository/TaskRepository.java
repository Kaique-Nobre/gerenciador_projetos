package com.dev.gerenciador_projetos.task.repository;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    boolean existsByNameAndProject(String name, Project project);

    List<Task> findAllByProject(Project project);

    Optional<Task> findByIdAndProject(UUID id, Project project);

    boolean existsByNameAndProjectAndIdNot(String name, Project project, UUID id);

    boolean existsByProjectAndStatusNot(Project project, StatusTask status);
}
