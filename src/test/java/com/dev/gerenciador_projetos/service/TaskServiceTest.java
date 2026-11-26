package com.dev.gerenciador_projetos.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.entity.Task;
import com.dev.gerenciador_projetos.task.repository.TaskRepository;
import com.dev.gerenciador_projetos.task.service.TaskService;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.dev.gerenciador_projetos.util.ProjectCreator.createProject;
import static com.dev.gerenciador_projetos.util.TaskCreator.createTaskRequest;
import static com.dev.gerenciador_projetos.util.UserCreator.createUser;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {
    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    private User user;

    @BeforeEach
    void setUp() {
        user = createUser();

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        user.getId().toString(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));;
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void create_ShouldCreateTask_WhenSuccessfully() {
        UUID projectId = UUID.randomUUID();

        Project project = createProject(user);

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(projectId, user))
                .thenReturn(Optional.of(project));

        when(taskRepository.existsByNameAndProject(request.name(), project))
                .thenReturn(false);

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponseDTO response = taskService.create(projectId, request);

        assertNotNull(response.id());
        assertEquals(request.name(), response.name());
        assertEquals(request.description(), response.description());
        assertEquals(StatusTask.IN_PROGRESS, response.status());
        assertNotNull(response.createdAt());
        assertNull(response.finishedAt());

        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void create_ShouldThrowConflictException_WhenTaskNameAlreadyExists() {
        UUID projectId = UUID.randomUUID();

        Project project = createProject(user);

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(projectId, user))
                .thenReturn(Optional.of(project));

        when(taskRepository.existsByNameAndProject(request.name(), project))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> taskService.create(projectId, request));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void create_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.create(projectId, request));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void create_ShouldThrowResourceNotFoundException_WhenProjectBelongsToAnotherUserOrAuthenticatedUserDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.create(projectId, request));

        verifyNoInteractions(taskRepository);
    }
}
