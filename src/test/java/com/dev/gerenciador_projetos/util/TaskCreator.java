package com.dev.gerenciador_projetos.util;

import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;

import java.time.OffsetDateTime;
import java.util.UUID;

public class TaskCreator {

    public static CreateTaskRequestDTO createTaskRequest() {
        return new CreateTaskRequestDTO(
                "Implement authentication",
                "Implement JWT authentication");

    }

    public static TaskResponseDTO createTaskResponse(CreateTaskRequestDTO request) {
        return new TaskResponseDTO(
                UUID.randomUUID(),
                request.name(),
                request.description(),
                OffsetDateTime.now(),
                null,
                StatusTask.IN_PROGRESS
        );
    }
}
