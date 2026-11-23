package com.dev.gerenciador_projetos.controller;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.controller.ProjectController;
import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.dev.gerenciador_projetos.util.ProjectCreator.createProjectDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsInAnyOrder;

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
public class ProjectControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectService projectService;

    @Test
    void create_ShoudCreateProject_WhenSuccessfully() throws Exception {
        CreateProjectRequestDTO request = createProjectDTO();
        ProjectResponseDTO responseDTO = new ProjectResponseDTO(
                UUID.randomUUID(),
                "project",
                "description",
                OffsetDateTime.now());

        when(projectService.create(request)).thenReturn(responseDTO);

        mockMvc.perform(post("/project/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void create_ShoudReturnConflict_WhenProjectALreadyExist() throws Exception {
        CreateProjectRequestDTO request = createProjectDTO();

        doThrow(new ConflictException("Project with name:" +request.name()+ " already exist"))
                .when(projectService).create(request);

        mockMvc.perform(post("/project/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void findAll_ShouldReturnProjects_WhenSuccessfully() throws Exception {
        ProjectResponseDTO project1 = new ProjectResponseDTO(
                UUID.randomUUID(),
                "Project 1",
                "Description 1",
                OffsetDateTime.now()
        );

        ProjectResponseDTO project2 = new ProjectResponseDTO(
                UUID.randomUUID(),
                "Project 2",
                "Description 2",
                OffsetDateTime.now()
        );

        when(projectService.findAll())
                .thenReturn(List.of(project1, project2));

        mockMvc.perform(get("/project"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath(
                        "$[*].name",
                        containsInAnyOrder("Project 1", "Project 2")));

        verify(projectService).findAll();
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenNoProjectsExist() throws Exception {
        when(projectService.findAll())
                .thenReturn(List.of());

        mockMvc.perform(get("/project"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(projectService).findAll();
    }


    @Test
    void findById_ShouldReturnProject_WhenSuccessfully() throws Exception {
        UUID projectId = UUID.randomUUID();

        ProjectResponseDTO response = new ProjectResponseDTO(
                projectId,
                "My project",
                "Project description",
                OffsetDateTime.now()
        );

        when(projectService.findById(projectId))
                .thenReturn(response);

        mockMvc.perform(get("/project/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.name").value("My project"))
                .andExpect(jsonPath("$.description").value("Project description"));

        verify(projectService).findById(projectId);
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(projectService.findById(projectId))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(get("/project/{id}", projectId))
                .andExpect(status().isNotFound());

        verify(projectService).findById(projectId);
    }


}
