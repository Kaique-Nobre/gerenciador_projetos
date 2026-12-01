package com.dev.gerenciador_projetos.project.controller;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService service;

    @PostMapping("/create")
    public ResponseEntity<ProjectResponseDTO> create(@RequestBody @Valid CreateProjectRequestDTO requestDTO) {
        ProjectResponseDTO responseDTO = service.create(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponseDTO>> findAll() {
        List<ProjectResponseDTO> projects = service.findAll();

        return ResponseEntity.ok(projects);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> findById(@PathVariable UUID id) {
        ProjectResponseDTO responseDTO = service.findById(id);

        return ResponseEntity.ok(responseDTO);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> update(@PathVariable UUID id,
                                                     @RequestBody @Valid UpdateProjectRequestDTO requestDTO) {

        ProjectResponseDTO responseDTO = service.update(id, requestDTO);

        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{projectId}/complete")
    public ResponseEntity<ProjectResponseDTO> complete(@PathVariable UUID projectId) {
        ProjectResponseDTO response = service.complete(projectId);
        return ResponseEntity.ok(response);
    }
}
