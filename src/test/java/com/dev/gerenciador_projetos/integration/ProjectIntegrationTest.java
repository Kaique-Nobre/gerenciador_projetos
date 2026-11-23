package com.dev.gerenciador_projetos.integration;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @BeforeEach
    void cleanDatabase() {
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
