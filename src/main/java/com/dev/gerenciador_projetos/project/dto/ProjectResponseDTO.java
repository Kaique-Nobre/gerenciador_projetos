package com.dev.gerenciador_projetos.project.dto;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProjectResponseDTO(
        UUID id,
        String name,
        String description,
        OffsetDateTime dateCreation,
        StatusProject status
) {
    public static ProjectResponseDTO toProjectDTO(Project project) {
        return new ProjectResponseDTO(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getDateCreation(),
                project.getStatus()
        );
    }
}
