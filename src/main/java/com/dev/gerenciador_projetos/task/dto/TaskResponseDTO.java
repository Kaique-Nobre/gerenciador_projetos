package com.dev.gerenciador_projetos.task.dto;

import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TaskResponseDTO(
        @Schema(description = "Task ID")
        UUID id,

        @Schema(description = "Task name")
        String name,

        @Schema(description = "Task description")
        String description,

        @Schema(description = "date of creation of the task")
        OffsetDateTime createdAt,

        @Schema(description = "date of completion of the task")
        OffsetDateTime finishedAt,

        @Schema(description = "Task status", example = "COMPLETED")
        StatusTask status
) {
    public static TaskResponseDTO toTaskDTO(Task task) {
        return new TaskResponseDTO(
                task.getId(),
                task.getName(),
                task.getDescription(),
                task.getCreatedAt(),
                task.getFinishedAt(),
                task.getStatus()
        );
    }
}
