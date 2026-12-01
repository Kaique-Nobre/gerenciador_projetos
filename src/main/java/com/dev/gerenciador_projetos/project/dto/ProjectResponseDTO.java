package com.dev.gerenciador_projetos.project.dto;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProjectResponseDTO(
        @Schema(description = "Project ID")
        UUID id,

        @Schema(description = "Project name")
        String name,

        @Schema(description = "Project description")
        String description,

        @Schema(description = "date of creation of the project")
        OffsetDateTime dateCreation,

        @Schema(description = "Project status", example = "IN_PROGRESS")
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
