package com.dev.gerenciador_projetos.project.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequestDTO(
        @NotBlank
        @Size(min = 1, max = 20)
        @Schema(description = "Project name")
        String name,

        @Size(max = 100)
        @Schema(description = "Project description")
        String description
) {
}
