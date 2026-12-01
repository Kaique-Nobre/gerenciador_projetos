package com.dev.gerenciador_projetos.task.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequestDTO(
        @NotBlank
        @Size(max = 100)
        @Schema(description = "Task name")
        String name,

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Task description")
        String description
) {}
