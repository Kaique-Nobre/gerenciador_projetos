package com.dev.gerenciador_projetos.task.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTaskRequestDTO(

        @Pattern(regexp = "(?s).*\\S.*")
        @Size(max = 100)
        String name,

        @Pattern(regexp = "(?s).*\\S.*")
        @Size(max = 255)
        String description

) {
    @AssertTrue(message = "At least one field must be provided")
    public boolean isAtLeastOneFieldProvided() {
        return name != null || description != null;
    }
}