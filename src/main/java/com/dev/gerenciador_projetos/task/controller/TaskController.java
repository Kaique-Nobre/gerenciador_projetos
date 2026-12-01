package com.dev.gerenciador_projetos.task.controller;

import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.dto.UpdateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Task")
@RestController
@RequestMapping("/project/{projectId}/tasks")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class TaskController {
    private final TaskService taskService;

    @PostMapping
    @Operation(summary = "Create a task")
    public ResponseEntity<TaskResponseDTO> create(@PathVariable UUID projectId,
                                                  @RequestBody @Valid CreateTaskRequestDTO requestDTO) {
        TaskResponseDTO responseDTO = taskService.create(projectId, requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @GetMapping
    @Operation(summary = "List all tasks in a project")
    public ResponseEntity<List<TaskResponseDTO>> findAll(@PathVariable UUID projectId) {
        List<TaskResponseDTO> response = taskService.findAll(projectId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{taskId}")
    @Operation(summary = "Search for a task by ID")
    public ResponseEntity<TaskResponseDTO> findById(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId
    ) {
        TaskResponseDTO response = taskService.findById(projectId, taskId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{taskId}")
    @Operation(summary = "Update a task", description = "A user can only update their own tasks." +
            "A user can update just the task name or description." +
            "A completed task can't be updated.")
    public ResponseEntity<TaskResponseDTO> update(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @RequestBody @Valid UpdateTaskRequestDTO requestDTO
            ) {
        TaskResponseDTO response = taskService.update(projectId, taskId, requestDTO);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "Update a task", description = "A user can only delete their own tasks." +
            "A completed task can't be deleted.")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.delete(projectId, taskId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/complete")
    @Operation(summary = "Change the task status to COMPLETED", description = "A user can only complete their own tasks." +
            "A task can't be completed twice.")
    public ResponseEntity<TaskResponseDTO> complete(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId
    ) {
        TaskResponseDTO response = taskService.complete(projectId, taskId);
        return ResponseEntity.ok(response);
    }
}
