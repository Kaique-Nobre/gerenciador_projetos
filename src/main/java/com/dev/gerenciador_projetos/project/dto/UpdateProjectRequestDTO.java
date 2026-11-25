package com.dev.gerenciador_projetos.project.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequestDTO(
        @Pattern(
                regexp = "(?s).*\\S.*",
                message = "Project name cannot be blank"
        )
        @Size(min = 1, max = 20)
        String name,

        @Size(max = 100)
        String description
) {
}
