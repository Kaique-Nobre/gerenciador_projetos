package com.dev.gerenciador_projetos.task.dto;

import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TaskResponseDTO(
        UUID id,
        String name,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime finishedAt,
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
