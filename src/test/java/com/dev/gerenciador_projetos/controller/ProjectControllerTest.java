package com.dev.gerenciador_projetos.controller;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.controller.ProjectController;
import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
                OffsetDateTime.now(),
                StatusProject.IN_PROGRESS);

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
                OffsetDateTime.now(),
                StatusProject.IN_PROGRESS
        );

        ProjectResponseDTO project2 = new ProjectResponseDTO(
                UUID.randomUUID(),
                "Project 2",
                "Description 2",
                OffsetDateTime.now(),
                StatusProject.IN_PROGRESS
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
                OffsetDateTime.now(),
                StatusProject.IN_PROGRESS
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



    @Test
    void update_ShouldReturnUpdatedProject_WhenSuccessfully() throws Exception {
        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("Updated project", "Updated description");

        ProjectResponseDTO response = new ProjectResponseDTO(
                projectId,
                request.name(),
                request.description(),
                OffsetDateTime.now(),
                StatusProject.IN_PROGRESS
        );

        when(projectService.update(eq(projectId), any(UpdateProjectRequestDTO.class))).thenReturn(response);

        mockMvc.perform(patch("/project/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()));

        verify(projectService).update(eq(projectId), any(UpdateProjectRequestDTO.class));
    }

    @Test
    void update_ShouldReturnConflict_WhenNameAlreadyExists() throws Exception {
        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                "Existing project",
                "Description"
        );

        when(projectService.update(eq(projectId), any(UpdateProjectRequestDTO.class)))
                .thenThrow(new ConflictException("Project name already exists"));

        mockMvc.perform(patch("/project/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void update_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                "New name",
                null
        );

        when(projectService.update(eq(projectId), any(UpdateProjectRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(patch("/project/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }



    @Test
    void delete_ShouldReturnNoContent_WhenProjectIsDeleted() throws Exception {
        UUID projectId = UUID.randomUUID();

        doNothing().when(projectService).delete(projectId);

        mockMvc.perform(delete("/project/{id}", projectId))
                .andExpect(status().isNoContent());

        verify(projectService).delete(projectId);
    }

    @Test
    void delete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        doThrow(new ResourceNotFoundException("Project not found"))
                .when(projectService).delete(projectId);

        mockMvc.perform(delete("/project/{id}", projectId))
                .andExpect(status().isNotFound());

        verify(projectService).delete(projectId);
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenIdIsInvalid() throws Exception {
        mockMvc.perform(delete("/project/{id}", "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }



    @Test
    void complete_ShouldReturnOk_WhenProjectIsCompleted() throws Exception {
        UUID projectId = UUID.randomUUID();

        ProjectResponseDTO response = new ProjectResponseDTO(
                projectId,
                "Project name",
                "Project description",
                OffsetDateTime.now(),
                StatusProject.COMPLETED
        );

        when(projectService.complete(projectId)).thenReturn(response);

        mockMvc.perform(patch("/project/{projectId}/complete", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(projectService).complete(projectId);
    }

    @Test
    void complete_ShouldReturnConflict_WhenProjectHasPendingTasks() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(projectService.complete(projectId)).thenThrow(new ConflictException("Project has pending tasks"));

        mockMvc.perform(patch("/project/{projectId}/complete", projectId))
                .andExpect(status().isConflict());

        verify(projectService).complete(projectId);
    }

    @Test
    void complete_ShouldReturnConflict_WhenProjectIsAlreadyCompleted() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(projectService.complete(projectId)).thenThrow(new ConflictException("Project is already completed"));

        mockMvc.perform(patch("/project/{projectId}/complete", projectId))
                .andExpect(status().isConflict());

        verify(projectService).complete(projectId);
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(projectService.complete(projectId)).thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(patch("/project/{projectId}/complete", projectId))
                .andExpect(status().isNotFound());

        verify(projectService).complete(projectId);
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        mockMvc.perform(patch("/project/{projectId}/complete", "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }
}
