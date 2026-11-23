package com.dev.gerenciador_projetos.project.dto;

import com.dev.gerenciador_projetos.project.entity.Project;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProjectResponseDTO(
        UUID id,
        String name,
        String description,
        OffsetDateTime dateCreation
) {
    public static ProjectResponseDTO toProjectDTO(Project project) {
        return new ProjectResponseDTO(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getDateCreation()
        );
    }
}
