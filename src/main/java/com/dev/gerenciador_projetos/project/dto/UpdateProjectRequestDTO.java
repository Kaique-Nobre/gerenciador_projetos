package com.dev.gerenciador_projetos.project.dto;

import jakarta.validation.constraints.Size;

public record UpdateProjectRequestDTO(
        @Size(min = 1, max = 20)
        String name,

        @Size(max = 100)
        String description
) {
}
