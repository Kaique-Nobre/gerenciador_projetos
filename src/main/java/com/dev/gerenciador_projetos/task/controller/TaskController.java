package com.dev.gerenciador_projetos.task.controller;

import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.dto.UpdateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/project/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<TaskResponseDTO> create(@PathVariable UUID projectId,
                                                  @RequestBody @Valid CreateTaskRequestDTO requestDTO) {
        TaskResponseDTO responseDTO = taskService.create(projectId, requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @GetMapping
    public ResponseEntity<List<TaskResponseDTO>> findAll(@PathVariable UUID projectId) {
        List<TaskResponseDTO> response = taskService.findAll(projectId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponseDTO> findById(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId
    ) {
        TaskResponseDTO response = taskService.findById(projectId, taskId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{taskId}")
    public ResponseEntity<TaskResponseDTO> update(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @RequestBody @Valid UpdateTaskRequestDTO requestDTO
            ) {
        TaskResponseDTO response = taskService.update(projectId, taskId, requestDTO);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.delete(projectId, taskId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/complete")
    public ResponseEntity<TaskResponseDTO> complete(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId
    ) {
        TaskResponseDTO response = taskService.complete(projectId, taskId);
        return ResponseEntity.ok(response);
    }
}
