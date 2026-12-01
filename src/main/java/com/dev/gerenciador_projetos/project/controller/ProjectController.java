package com.dev.gerenciador_projetos.project.controller;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.service.ProjectService;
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

@Tag(name = "Project")
@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProjectController {
    private final ProjectService service;

    @PostMapping("/create")
    @Operation(summary = "Create a project")
    public ResponseEntity<ProjectResponseDTO> create(@RequestBody @Valid CreateProjectRequestDTO requestDTO) {
        ProjectResponseDTO responseDTO = service.create(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @GetMapping
    @Operation(summary = "List all user projects", description = "A user can only see their own projects.")
    public ResponseEntity<List<ProjectResponseDTO>> findAll() {
        List<ProjectResponseDTO> projects = service.findAll();

        return ResponseEntity.ok(projects);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Search for a project by ID", description = "A user can only search their own projects.")
    public ResponseEntity<ProjectResponseDTO> findById(@PathVariable UUID id) {
        ProjectResponseDTO responseDTO = service.findById(id);

        return ResponseEntity.ok(responseDTO);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a project", description = "A user can only update their own projects." +
            "A user can update just the project name or description.")
    public ResponseEntity<ProjectResponseDTO> update(@PathVariable UUID id,
                                                     @RequestBody @Valid UpdateProjectRequestDTO requestDTO) {

        ProjectResponseDTO responseDTO = service.update(id, requestDTO);

        return ResponseEntity.ok(responseDTO);
    }

    @Operation(summary = "Delete a project by ID", description = "A user can only delete their own projects.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{projectId}/complete")
    @Operation(summary = "Change the project status to COMPLETED", description = "A user can only complete their own projects." +
            "A project can't be completed twice." +
            "A project with incomplete tasks can't be completed.")
    public ResponseEntity<ProjectResponseDTO> complete(@PathVariable UUID projectId) {
        ProjectResponseDTO response = service.complete(projectId);
        return ResponseEntity.ok(response);
    }
}
