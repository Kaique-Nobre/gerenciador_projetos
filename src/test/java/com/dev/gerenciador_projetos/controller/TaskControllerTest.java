package com.dev.gerenciador_projetos.controller;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.task.controller.TaskController;
import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.dto.UpdateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.service.TaskService;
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

import static com.dev.gerenciador_projetos.util.TaskCreator.createTaskRequest;
import static com.dev.gerenciador_projetos.util.TaskCreator.createTaskResponse;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
public class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @Test
    void create_ShouldReturnCreated_WhenTaskIsCreated() throws Exception {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        TaskResponseDTO response = createTaskResponse(request);

        when(taskService.create(eq(projectId), any(CreateTaskRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.id().toString()))
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(taskService).create(eq(projectId), any(CreateTaskRequestDTO.class));
    }

    @Test
    void create_ShouldReturnConflict_WhenTaskNameAlreadyExists() throws Exception {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        when(taskService.create(eq(projectId), any(CreateTaskRequestDTO.class)))
                .thenThrow(new ConflictException("Task already exists"));

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        verify(taskService).create(eq(projectId), any(CreateTaskRequestDTO.class));
    }

    @Test
    void create_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        when(taskService.create(eq(projectId), any(CreateTaskRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(taskService).create(eq(projectId), any(CreateTaskRequestDTO.class));
    }

    @Test
    void create_ShouldReturnBadRequest_WhenTaskNameIsBlank() throws Exception {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "   ",
                "Implement JWT authentication"
        );

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void create_ShouldReturnBadRequest_WhenTaskDescriptionIsBlank() throws Exception {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "Implement authentication",
                ""
        );

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void create_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "Implement authentication",
                "Implement JWT authentication"
        );

        mockMvc.perform(post("/project/{projectId}/tasks", "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }



    @Test
    void findAll_ShouldReturnTasks_WhenProjectHasTasks() throws Exception {
        UUID projectId = UUID.randomUUID();

        List<TaskResponseDTO> response = List.of(
                new TaskResponseDTO(
                        UUID.randomUUID(),
                        "Implement authentication",
                        "Implement JWT authentication",
                        OffsetDateTime.now(),
                        null,
                        StatusTask.IN_PROGRESS
                ),
                new TaskResponseDTO(
                        UUID.randomUUID(),
                        "Create registration",
                        "Implement user registration",
                        OffsetDateTime.now(),
                        null,
                        StatusTask.IN_PROGRESS
                )
        );

        when(taskService.findAll(projectId)).thenReturn(response);

        mockMvc.perform(get("/project/{projectId}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Implement authentication"))
                .andExpect(jsonPath("$[1].name").value("Create registration"));

        verify(taskService).findAll(projectId);
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenProjectHasNoTasks() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(taskService.findAll(projectId)).thenReturn(List.of());

        mockMvc.perform(get("/project/{projectId}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(taskService).findAll(projectId);
    }

    @Test
    void findAll_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();

        when(taskService.findAll(projectId))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(get("/project/{projectId}/tasks", projectId))
                .andExpect(status().isNotFound());

        verify(taskService).findAll(projectId);
    }

    @Test
    void findAll_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        mockMvc.perform(get("/project/{projectId}/tasks", "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }



    @Test
    void findById_ShouldReturnTask_WhenTaskExistsInProject() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        TaskResponseDTO response = new TaskResponseDTO(
                taskId,
                "Implement authentication",
                "Implement JWT authentication",
                OffsetDateTime.now(),
                null,
                StatusTask.IN_PROGRESS
        );

        when(taskService.findById(projectId, taskId)).thenReturn(response);

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.name").value("Implement authentication"))
                .andExpect(jsonPath("$.description").value("Implement JWT authentication"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(taskService).findById(projectId, taskId);
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(taskService.findById(projectId, taskId))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).findById(projectId, taskId);
    }

    @Test
    void findById_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(taskService.findById(projectId, taskId))
                .thenThrow(new ResourceNotFoundException("Task not found"));

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).findById(projectId, taskId);
    }

    @Test
    void findById_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void findById_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        UUID projectId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", projectId, "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }



    @Test
    void delete_ShouldReturnNoContent_WhenTaskIsDeleted() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        doNothing().when(taskService).delete(projectId, taskId);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNoContent());

        verify(taskService).delete(projectId, taskId);
    }

    @Test
    void delete_ShouldReturnConflict_WhenTaskIsCompleted() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        doThrow(new ConflictException("Completed tasks cannot be deleted"))
                .when(taskService).delete(projectId, taskId);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isConflict());

        verify(taskService).delete(projectId, taskId);
    }

    @Test
    void delete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        doThrow(new ResourceNotFoundException("Project not found")).when(taskService).delete(projectId, taskId);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).delete(projectId, taskId);
    }

    @Test
    void delete_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        doThrow(new ResourceNotFoundException("Task not found")).when(taskService).delete(projectId, taskId);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).delete(projectId, taskId);
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        UUID projectId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }



    @Test
    void update_ShouldReturnOk_WhenTaskNameIsUpdated() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                null
        );

        TaskResponseDTO response = new TaskResponseDTO(
                taskId,
                request.name(),
                "Implement JWT authentication",
                OffsetDateTime.now(),
                null,
                StatusTask.IN_PROGRESS
        );

        when(taskService.update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value("Implement JWT authentication"));

        verify(taskService).update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class));
    }

    @Test
    void update_ShouldReturnOk_WhenTaskDescriptionIsUpdated() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                null,
                "Implement JWT authentication with refresh token"
        );

        TaskResponseDTO response = new TaskResponseDTO(
                taskId,
                "Implement authentication",
                request.description(),
                OffsetDateTime.now(),
                null,
                StatusTask.IN_PROGRESS
        );

        when(taskService.update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Implement authentication"))
                .andExpect(jsonPath("$.description").value(request.description()));

        verify(taskService).update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class));
    }

    @Test
    void update_ShouldReturnOk_WhenTaskNameAndDescriptionAreUpdated() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                "Implement JWT authentication with refresh token"
        );

        TaskResponseDTO response = new TaskResponseDTO(
                taskId,
                request.name(),
                request.description(),
                OffsetDateTime.now(),
                null,
                StatusTask.IN_PROGRESS
        );

        when(taskService.update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()));

        verify(taskService).update(eq(projectId), eq(taskId), any(UpdateTaskRequestDTO.class));
    }

    @Test
    void update_ShouldReturnBadRequest_WhenTaskNameIsBlank() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("   ", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void update_ShouldReturnBadRequest_WhenTaskDescriptionIsBlank() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(null, "   ");

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void update_ShouldReturnBadRequest_WhenNoFieldIsProvided() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(null, null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void update_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", "invalid-uuid", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void update_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        UUID projectId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }



    @Test
    void complete_ShouldReturnOk_WhenTaskIsCompleted() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        TaskResponseDTO response = new TaskResponseDTO(
                taskId,
                "Task name",
                "Task description",
                OffsetDateTime.now(),
                null,
                StatusTask.COMPLETED
        );

        when(taskService.complete(projectId, taskId)).thenReturn(response);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.name").value("Task name"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(taskService).complete(projectId, taskId);
    }

    @Test
    void complete_ShouldReturnConflict_WhenTaskIsAlreadyCompleted() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(taskService.complete(projectId, taskId)).thenThrow(new ConflictException("Task is already completed"));

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, taskId))
                .andExpect(status().isConflict());

        verify(taskService).complete(projectId, taskId);
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(taskService.complete(projectId, taskId))
                .thenThrow(new ResourceNotFoundException("Project not found"));

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).complete(projectId, taskId);
    }

    @Test
    void complete_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(taskService.complete(projectId, taskId)).thenThrow(new ResourceNotFoundException("Task not found"));

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, taskId))
                .andExpect(status().isNotFound());

        verify(taskService).complete(projectId, taskId);
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        UUID projectId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }
}
