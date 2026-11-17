package com.dev.gerenciador_projetos.project.controller;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService service;

    @PostMapping("/create")
    public ResponseEntity<Void> create(@RequestBody @Valid CreateProjectRequestDTO requestDTO) {
        service.create(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
