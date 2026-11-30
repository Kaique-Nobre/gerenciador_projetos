package com.dev.gerenciador_projetos.integration;

import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.UpdateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;
import com.dev.gerenciador_projetos.task.repository.TaskRepository;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.util.List;

import static com.dev.gerenciador_projetos.util.ProjectCreator.createProject;
import static com.dev.gerenciador_projetos.util.TaskCreator.createTaskRequest;
import static com.dev.gerenciador_projetos.util.UserCreator.createUser;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class TaskIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void create_ShouldCreateTask_WhenDataIsValid() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        project = projectRepository.save(project);

        CreateTaskRequestDTO request = createTaskRequest();

        MvcResult result = mockMvc.perform(post("/project/{projectId}/tasks", project.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn();

        UUID taskId = UUID.fromString(
                JsonPath.read(result.getResponse().getContentAsString(), "$.id")
        );

        Task savedTask = taskRepository.findById(taskId).orElseThrow();

        assertEquals(request.name(), savedTask.getName());
        assertEquals(request.description(), savedTask.getDescription());
        assertEquals(project.getId(), savedTask.getProject().getId());
        assertEquals(StatusTask.IN_PROGRESS, savedTask.getStatus());
        assertNotNull(savedTask.getCreatedAt());
        assertNull(savedTask.getFinishedAt());
    }

    @Test
    void create_ShouldReturnConflict_WhenTaskNameAlreadyExistsInProject() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        project = projectRepository.save(project);

        Task existingTask = Task.create(
                "Implement authentication",
                "Existing task",
                project
        );

        taskRepository.save(existingTask);

        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "Implement authentication",
                "Another task with the same name"
        );

        mockMvc.perform(post("/project/{projectId}/tasks", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        assertEquals(1, taskRepository.count());
    }

    @Test
    void create_ShouldAllowSameTaskName_WhenProjectsAreDifferent() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));
        Project project2 = projectRepository.save(createProject(user));

        CreateTaskRequestDTO request = createTaskRequest();

        mockMvc.perform(post("/project/{projectId}/tasks", project1.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/project/{projectId}/tasks", project2.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        assertEquals(2, taskRepository.count());
    }

    @Test
    void create_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        mockMvc.perform(post("/project/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void create_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User owner = createUser();
        userRepository.save(owner);

        Project project = projectRepository.save(createProject(owner));

        User anotherUser = saveUser();

        autenticateUser(anotherUser);

        CreateTaskRequestDTO request = createTaskRequest();

        mockMvc.perform(post("/project/{projectId}/tasks", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void create_ShouldReturnBadRequest_WhenTaskNameIsBlank() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "   ",
                "Implement JWT authentication"
        );

        mockMvc.perform(post("/project/{projectId}/tasks", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void create_ShouldReturnBadRequest_WhenTaskDescriptionIsBlank() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        CreateTaskRequestDTO request = new CreateTaskRequestDTO(
                "Implement authentication",
                "   "
        );

        mockMvc.perform(post("/project/{projectId}/tasks", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertEquals(0, taskRepository.count());
    }



    @Test
    void findAll_ShouldReturnOnlyProjectTasks_WhenProjectHasTasks() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));
        Project project2 = projectRepository.save(createProject(user));

        Task task1 = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project1
        );

        Task task2 = Task.create(
                "Create registration",
                "Implement user registration",
                project1
        );

        Task task3 = Task.create(
                "Create dashboard",
                "Implement project dashboard",
                project2
        );

        taskRepository.saveAll(List.of(task1, task2, task3));

        mockMvc.perform(get("/project/{projectId}/tasks", project1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name",
                        containsInAnyOrder(
                                "Implement authentication",
                                "Create registration"
                        )));
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenProjectHasNoTasks() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        mockMvc.perform(get("/project/{projectId}/tasks", project.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void findAll_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        saveUser();

        User anotherUser = createUser();
        anotherUser = userRepository.save(anotherUser);

        Project project = projectRepository.save(createProject(anotherUser));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        taskRepository.save(task);


        mockMvc.perform(get("/project/{projectId}/tasks", project.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks", projectId))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        saveUser();

        mockMvc.perform(get("/project/{projectId}/tasks", "invalid-uuid"))
                .andExpect(status().isBadRequest());
    }



    @Test
    void findById_ShouldReturnTask_WhenTaskExistsInProject() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(task.getId().toString()))
                .andExpect(jsonPath("$.name").value("Implement authentication"))
                .andExpect(jsonPath("$.description").value("Implement JWT authentication"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(task.getName(), savedTask.getName());
        assertEquals(task.getDescription(), savedTask.getDescription());
        assertEquals(project.getId(), savedTask.getProject().getId());
    }

    @Test
    void findById_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", project.getId(), taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_ShouldReturnNotFound_WhenTaskBelongsToAnotherProject() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));
        Project project2 = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project2
        );

        task = taskRepository.save(task);

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", project1.getId(), task.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User owner = createUser();
        owner = userRepository.save(owner);

        Project project = projectRepository.save(createProject(owner));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        saveUser();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        saveUser();

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findById_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        mockMvc.perform(get("/project/{projectId}/tasks/{taskId}", project.getId(), "invalid-uuid"))
                .andExpect(status().isBadRequest());
    }



    @Test
    void delete_ShouldDeleteTask_WhenTaskIsNotCompleted() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task1 = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        Task task2 = Task.create(
                "Create registration",
                "Implement user registration",
                project
        );

        taskRepository.saveAll(List.of(task1, task2));

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project.getId(), task1.getId()))
                .andExpect(status().isNoContent());

        assertFalse(taskRepository.existsById(task1.getId()));
        assertTrue(taskRepository.existsById(task2.getId()));
        assertEquals(1, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnConflict_WhenTaskIsCompleted() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task.completeTask();

        taskRepository.save(task);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId()))
                .andExpect(status().isConflict());

        assertTrue(taskRepository.existsById(task.getId()));
        assertEquals(1, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User owner = createUser();
        owner = userRepository.save(owner);

        Project project = projectRepository.save(createProject(owner));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        taskRepository.save(task);

        saveUser();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId()))
                .andExpect(status().isNotFound());

        assertTrue(taskRepository.existsById(task.getId()));
        assertEquals(1, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnNotFound_WhenTaskBelongsToAnotherProject() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));
        Project project2 = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project2
        );

        taskRepository.save(task);

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project1.getId(), task.getId()))
                .andExpect(status().isNotFound());

        assertTrue(taskRepository.existsById(task.getId()));
        assertEquals(1, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project.getId(), taskId))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        saveUser();

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        mockMvc.perform(delete("/project/{projectId}/tasks/{taskId}", project.getId(), "invalid-uuid"))
                .andExpect(status().isBadRequest());

        assertEquals(0, taskRepository.count());
    }



    @Test
    void update_ShouldUpdateTaskName_WhenOnlyNameIsProvided() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                null
        );

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value("Implement JWT authentication"));

        Task updatedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(request.name(), updatedTask.getName());
        assertEquals("Implement JWT authentication", updatedTask.getDescription());
    }

    @Test
    void update_ShouldUpdateTaskDescription_WhenOnlyDescriptionIsProvided() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                null,
                "Implement JWT authentication with refresh token"
        );

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Implement authentication"))
                .andExpect(jsonPath("$.description").value(request.description()));

        Task updatedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement authentication", updatedTask.getName());
        assertEquals(request.description(), updatedTask.getDescription());
    }

    @Test
    void update_ShouldUpdateTaskNameAndDescription_WhenBothAreProvided() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                "Implement JWT authentication with refresh token"
        );

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()));

        Task updatedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(request.name(), updatedTask.getName());
        assertEquals(request.description(), updatedTask.getDescription());
    }

    @Test
    void update_ShouldReturnConflict_WhenTaskIsCompleted() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task.completeTask();

        task = taskRepository.save(task);

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New task name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement authentication", savedTask.getName());
        assertEquals("Implement JWT authentication", savedTask.getDescription());
        assertEquals(StatusTask.COMPLETED, savedTask.getStatus());
    }

    @Test
    void update_ShouldReturnConflict_WhenTaskNameAlreadyExistsInProject() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task1 = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        Task task2 = Task.create(
                "Create registration",
                "Implement user registration",
                project
        );

        taskRepository.saveAll(List.of(task1, task2));

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication",
                null
        );

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task2.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        Task savedTask = taskRepository.findById(task2.getId()).orElseThrow();

        assertEquals("Create registration", savedTask.getName());
        assertEquals("Implement user registration", savedTask.getDescription());
    }

    @Test
    void update_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User owner = createUser();
        owner = userRepository.save(owner);

        Project project = projectRepository.save(createProject(owner));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task = taskRepository.save(task);

        saveUser();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New task name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement authentication", savedTask.getName());
    }

    @Test
    void update_ShouldReturnNotFound_WhenTaskBelongsToAnotherProject() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));
        Project project2 = projectRepository.save(createProject(user));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project2
        );

        task = taskRepository.save(task);

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New task name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project1.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement authentication", savedTask.getName());
    }

    @Test
    void update_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void update_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void update_ShouldReturnBadRequest_WhenTaskNameIsBlank() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = taskRepository.save(
                Task.create("Implement authentication", "Implement JWT authentication", project)
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("   ", null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement authentication", savedTask.getName());
    }

    @Test
    void update_ShouldReturnBadRequest_WhenTaskDescriptionIsBlank() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = taskRepository.save(
                Task.create("Implement authentication", "Implement JWT authentication", project)
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(null, "   ");

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        Task savedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals("Implement JWT authentication", savedTask.getDescription());
    }

    @Test
    void update_ShouldReturnBadRequest_WhenNoFieldIsProvided() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task = taskRepository.save(
                Task.create("Implement authentication", "Implement JWT authentication", project)
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(null, null);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}", project.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertTrue(taskRepository.existsById(task.getId()));
    }



    @Test
    void complete_ShouldCompleteTask_WhenTaskIsInProgress() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));
        Task task = taskRepository.save(Task.create("Task name", "Task description", project));

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project.getId(), task.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(task.getId().toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        Task updatedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(StatusTask.COMPLETED, updatedTask.getStatus());
    }

    @Test
    void complete_ShouldReturnConflict_WhenTaskIsAlreadyCompleted() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));
        Task task = Task.create("Task name", "Task description", project);
        task.completeTask();
        taskRepository.save(task);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project.getId(), task.getId()))
                .andExpect(status().isConflict());

        Task unchangedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(StatusTask.COMPLETED, unchangedTask.getStatus());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", projectId, taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User owner = createUser();
        userRepository.save(owner);

        Project project = projectRepository.save(createProject(owner));

        Task task = Task.create("Task name", "Task description", project);
        taskRepository.save(task);

        saveUser();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project.getId(), task.getId()))
                .andExpect(status().isNotFound());

        Task unchangedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(StatusTask.IN_PROGRESS, unchangedTask.getStatus());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenTaskBelongsToAnotherProject() throws Exception {
        User user = saveUser();

        Project project1 = projectRepository.save(createProject(user));

        Project project2 = createProject(user);
        project2.changeName("project 2");
        projectRepository.save(project2);

        Task task = Task.create("Task name", "Task description", project2);
        taskRepository.save(task);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project1.getId(), task.getId()))
                .andExpect(status().isNotFound());

        Task unchangedTask = taskRepository.findById(task.getId()).orElseThrow();

        assertEquals(StatusTask.IN_PROGRESS, unchangedTask.getStatus());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenTaskDoesNotExist() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project.getId(), taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        saveUser();

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", "invalid-uuid", taskId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenTaskIdIsInvalid() throws Exception {
        User user = saveUser();

        Project project = createProject(user);

        mockMvc.perform(patch("/project/{projectId}/tasks/{taskId}/complete", project.getId(), "invalid-uuid"))
                .andExpect(status().isBadRequest());
    }

    private User saveUser() {
        User user = createUser();
        userRepository.save(user);
        autenticateUser(user);
        return user;
    }

    protected void autenticateUser(User user) {
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        user.getId().toString(),
                        null,
                        authenticatedUser.getAuthorities()
                );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }
}
