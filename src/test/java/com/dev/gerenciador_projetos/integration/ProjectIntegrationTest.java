package com.dev.gerenciador_projetos.integration;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
import com.dev.gerenciador_projetos.task.entity.Task;
import com.dev.gerenciador_projetos.task.repository.TaskRepository;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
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
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static com.dev.gerenciador_projetos.util.ProjectCreator.createProject;
import static com.dev.gerenciador_projetos.util.ProjectCreator.createProjectDTO;
import static com.dev.gerenciador_projetos.util.UserCreator.createUser;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsInAnyOrder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ProjectIntegrationTest {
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
    void cleanDatabase() {
        taskRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void create_ShouldCreateProject_WhenSuccessfully() throws Exception {
        saveUser();

        CreateProjectRequestDTO request = createProjectDTO();

        mockMvc.perform(post("/project/create")
                        .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        List<Project> projects = projectRepository.findAll();

        assertEquals(1, projects.size());
        assertEquals(request.name(), projects.get(0).getName());
    }

    @Test
    void create_ShouldReturnConflict_WhenUserTriesToCreateProjectWithSameName() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        CreateProjectRequestDTO request = createProjectDTO();

        mockMvc.perform(post("/project/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        List<Project> projects = projectRepository.findAll();

        assertEquals(1, projects.size());
    }

    @Test
    void create_ShouldCreateProject_WhenTwoDifferentUserCreateProjectsWithSameNames() throws Exception {
        User user1 = saveUser();
        Project project1 = createProject(user1);
        projectRepository.save(project1);

        User user2 = User.create("user2@email.com", "password");
        autenticateUser(user2);
        userRepository.save(user2);

        CreateProjectRequestDTO request = createProjectDTO();

        mockMvc.perform(post("/project/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        List<Project> projects = projectRepository.findAll();

        assertEquals(2, projects.size());
        assertEquals(projects.get(1).getName(), projects.get(0).getName());
        assertNotEquals(projects.get(1).getUser(), projects.get(0).getUser());
    }



    @Test
    void findAll_ShouldReturnOnlyAuthenticatedUserProjects_WhenSuccessfully() throws Exception {
        User user1 = saveUser();

        Project project1 = createProject(user1);
        Project project2 = Project.create("Another project", "Another description", user1);

        projectRepository.saveAll(List.of(project1, project2));

        User user2 = User.create("user2@email.com", "password");
        userRepository.save(user2);

        Project project3 = Project.create("User 2 project", "Another description", user2);

        projectRepository.save(project3);

        mockMvc.perform(get("/project"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath(
                        "$[*].name",
                        containsInAnyOrder("project", "Another project")
                ));
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenUserHasNoProjects() throws Exception {
        saveUser();

        mockMvc.perform(get("/project"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }



    @Test
    void findById_ShouldReturnProject_WhenProjectBelongsToAuthenticatedUser() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        mockMvc.perform(get("/project/{id}", project.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(project.getId().toString()))
                .andExpect(jsonPath("$.name").value(project.getName()))
                .andExpect(jsonPath("$.description").value(project.getDescription()));
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        mockMvc.perform(get("/project/{id}", projectId))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        saveUser();

        User anotherUser = User.create("another@email.com", "password");
        userRepository.save(anotherUser);

        Project project = createProject(anotherUser);
        projectRepository.save(project);

        mockMvc.perform(get("/project/{id}", project.getId()))
                .andExpect(status().isNotFound());
    }



    @Test
    void update_ShouldUpdateProject_WhenSuccessfully() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                "Updated project",
                "Updated description"
        );

        mockMvc.perform(patch("/project/{id}", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.description").value(request.description()));

        Project updatedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(request.name(), updatedProject.getName());
        assertEquals(request.description(), updatedProject.getDescription());
    }

    @Test
    void update_ShouldReturnConflict_WhenNameAlreadyExists() throws Exception {
        User user = saveUser();

        Project project1 = createProject(user);
        Project project2 = Project.create(
                "Another project",
                "Description",
                user
        );

        projectRepository.saveAll(List.of(project1, project2));

        String originalName = project2.getName();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                project1.getName(),
                "Updated description"
        );

        mockMvc.perform(patch("/project/{id}", project2.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        Project unchangedProject = projectRepository.findById(project2.getId()).orElseThrow();

        assertEquals(originalName, unchangedProject.getName());
        assertEquals("Description", unchangedProject.getDescription());
    }

    @Test
    void update_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        saveUser();

        User anotherUser = User.create("another@email.com", "password");
        userRepository.save(anotherUser);

        Project project = createProject(anotherUser);
        projectRepository.save(project);

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                "Updated name",
                "Updated description"
        );

        mockMvc.perform(patch("/project/{id}", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        Project unchangedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(project.getName(), unchangedProject.getName());
        assertEquals(project.getDescription(), unchangedProject.getDescription());
    }

    @Test
    void update_ShouldUpdateOnlyDescription_WhenNameIsNull() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        String originalName = project.getName();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                null,
                "New description"
        );

        mockMvc.perform(patch("/project/{id}", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(originalName))
                .andExpect(jsonPath("$.description").value(request.description()));

        Project updatedProject = projectRepository.findById(project.getId())
                .orElseThrow();

        assertEquals(originalName, updatedProject.getName());
        assertEquals(request.description(), updatedProject.getDescription());
    }

    @Test
    void update_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(
                "New name",
                "New description"
        );

        mockMvc.perform(patch("/project/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }



    @Test
    void delete_ShouldDeleteProjectAndItsTasks_WhenProjectBelongsToAuthenticatedUser() throws Exception {
        User user = saveUser();

        Project project = projectRepository.save(createProject(user));

        Task task1 = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        Task task2 = Task.create(
                "Create user registration",
                "Implement user registration",
                project
        );

        taskRepository.saveAll(List.of(task1, task2));

        assertEquals(2, taskRepository.count());

        mockMvc.perform(delete("/project/{id}", project.getId()))
                .andExpect(status().isNoContent());

        assertTrue(projectRepository.findById(project.getId()).isEmpty());

        assertTrue(taskRepository.findById(task1.getId()).isEmpty());
        assertTrue(taskRepository.findById(task2.getId()).isEmpty());

        assertEquals(0, taskRepository.count());
    }

    @Test
    void delete_ShouldNotDeleteProjectOrTasks_WhenProjectBelongsToAnotherUser() throws Exception {
        saveUser();

        User anotherUser = createUser();
        userRepository.save(anotherUser);

        Project project = projectRepository.save(createProject(anotherUser));

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        taskRepository.save(task);

        mockMvc.perform(delete("/project/{id}", project.getId()))
                .andExpect(status().isNotFound());

        assertTrue(projectRepository.findById(project.getId()).isPresent());
        assertTrue(taskRepository.findById(task.getId()).isPresent());

        assertEquals(1, taskRepository.count());
    }

    @Test
    void delete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        mockMvc.perform(delete("/project/{id}", projectId))
                .andExpect(status().isNotFound());

        assertTrue(projectRepository.findById(projectId).isEmpty());
    }

    @Test
    void delete_ShouldReturnBadRequest_WhenIdIsInvalid() throws Exception {
        saveUser();

        mockMvc.perform(delete("/project/{id}", "invalid-uuid"))
                .andExpect(status().isBadRequest());
    }



    @Test
    void complete_ShouldCompleteProject_WhenAllTasksAreCompleted() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        Task task1 = Task.create("Task 1", "Description 1", project);
        Task task2 = Task.create("Task 2", "Description 2", project);

        task1.completeTask();
        task2.completeTask();

        taskRepository.saveAll(List.of(task1, task2));

        mockMvc.perform(patch("/project/{projectId}/complete", project.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(project.getId().toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        Project updatedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(StatusProject.COMPLETED, updatedProject.getStatus());
    }

    @Test
    void complete_ShouldCompleteProject_WhenProjectHasNoTasks() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        mockMvc.perform(patch("/project/{projectId}/complete", project.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        Project updatedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(StatusProject.COMPLETED, updatedProject.getStatus());
    }

    @Test
    void complete_ShouldReturnConflict_WhenProjectHasPendingTasks() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        projectRepository.save(project);

        Task completedTask = Task.create("Task 1", "Description 1", project);
        completedTask.completeTask();

        Task pendingTask = Task.create("Task 2", "Description 2", project);

        taskRepository.saveAll(List.of(completedTask, pendingTask));

        mockMvc.perform(patch("/project/{projectId}/complete", project.getId()))
                .andExpect(status().isConflict());

        Project unchangedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(StatusProject.IN_PROGRESS, unchangedProject.getStatus());
    }

    @Test
    void complete_ShouldReturnConflict_WhenProjectIsAlreadyCompleted() throws Exception {
        User user = saveUser();

        Project project = createProject(user);
        project.completeProject();

        projectRepository.save(project);

        mockMvc.perform(patch("/project/{projectId}/complete", project.getId()))
                .andExpect(status().isConflict());

        Project unchangedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(StatusProject.COMPLETED, unchangedProject.getStatus());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectBelongsToAnotherUser() throws Exception {
        User user = createUser();
        userRepository.save(user);

        Project project = createProject(user);
        projectRepository.save(project);

        saveUser();

        mockMvc.perform(patch("/project/{projectId}/complete", project.getId()))
                .andExpect(status().isNotFound());

        Project unchangedProject = projectRepository.findById(project.getId()).orElseThrow();

        assertEquals(StatusProject.IN_PROGRESS, unchangedProject.getStatus());
    }

    @Test
    void complete_ShouldReturnNotFound_WhenProjectDoesNotExist() throws Exception {
        saveUser();

        UUID projectId = UUID.randomUUID();

        mockMvc.perform(patch("/project/{projectId}/complete", projectId))
                .andExpect(status().isNotFound());
    }

    @Test
    void complete_ShouldReturnBadRequest_WhenProjectIdIsInvalid() throws Exception {
        saveUser();

        mockMvc.perform(patch("/project/{projectId}/complete", "invalid-uuid"))
                .andExpect(status().isBadRequest());
    }

    private User saveUser() {
        User user = createUser();
        autenticateUser(user);
        userRepository.save(user);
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
