package com.dev.gerenciador_projetos.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.task.dto.CreateTaskRequestDTO;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
import com.dev.gerenciador_projetos.task.dto.UpdateTaskRequestDTO;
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
      Project project = createProject(user);

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.existsByNameAndProject(request.name(), project))
                .thenReturn(false);

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponseDTO response = taskService.create(project.getId(), request);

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
        Project project = createProject(user);

        CreateTaskRequestDTO request = createTaskRequest();

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.existsByNameAndProject(request.name(), project))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> taskService.create(project.getId(), request));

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



    @Test
    void findAll_ShouldReturnTasks_WhenProjectHasTasks() {
        Project project = createProject(user);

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

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findAllByProject(project))
                .thenReturn(List.of(task1, task2));

        List<TaskResponseDTO> response = taskService.findAll(project.getId());

        assertEquals(2, response.size());

        assertEquals(task1.getName(), response.get(0).name());
        assertEquals(task2.getName(), response.get(1).name());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).findAllByProject(project);
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenProjectHasNoTasks() {
        Project project = createProject(user);

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findAllByProject(project))
                .thenReturn(List.of());

        List<TaskResponseDTO> response = taskService.findAll(project.getId());

        assertTrue(response.isEmpty());

        verify(taskRepository).findAllByProject(project);
    }

    @Test
    void findAll_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.findAll(projectId));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void findAll_ShouldThrowResourceNotFoundException_WhenProjectBelongsToAnotherUser() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.findAll(projectId));

        verifyNoInteractions(taskRepository);
    }



    @Test
    void findById_ShouldReturnTask_WhenTaskExistsInProject() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        TaskResponseDTO response = taskService.findById(project.getId(), task.getId());

        assertNotNull(response);
        assertEquals(task.getId(), response.id());
        assertEquals(task.getName(), response.name());
        assertEquals(task.getDescription(), response.description());
        assertEquals(StatusTask.IN_PROGRESS, response.status());
        assertNotNull(response.createdAt());
        assertNull(response.finishedAt());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).findByIdAndProject(task.getId(), project);
    }

    @Test
    void findById_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExistOrBelongsToAnotherUser() {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.findById(projectId, taskId));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void findById_ShouldThrowResourceNotFoundException_WhenTaskDoesNotExistInProject() {
        Project project = createProject(user);
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(taskId, project))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.findById(project.getId(), taskId));

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).findByIdAndProject(taskId, project);
    }



    @Test
    void delete_ShouldDeleteTask_WhenTaskIsNotCompleted() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        taskService.delete(project.getId(), task.getId());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).findByIdAndProject(task.getId(), project);
        verify(taskRepository).delete(task);
    }

    @Test
    void delete_ShouldThrowConflictException_WhenTaskIsCompleted() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task.completeTask();

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        assertThrows(ConflictException.class, () -> taskService.delete(project.getId(), task.getId()));

        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    void delete_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExistOrBelongsToAnotherUser() {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.delete(projectId, taskId));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void delete_ShouldThrowResourceNotFoundException_WhenTaskDoesNotExistInProject() {
        Project project = createProject(user);
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(taskId, project)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.delete(project.getId(), taskId));

        verify(taskRepository, never()).delete(any(Task.class));
    }



    @Test
    void update_ShouldUpdateTaskName_WhenOnlyNameIsProvided() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                null
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        when(taskRepository.existsByNameAndProjectAndIdNot(
                request.name(), project, task.getId()
        )).thenReturn(false);

        TaskResponseDTO response = taskService.update(project.getId(), task.getId(), request);

        assertEquals(request.name(), response.name());
        assertEquals("Implement JWT authentication", response.description());

        verify(taskRepository).existsByNameAndProjectAndIdNot(
                request.name(), project, task.getId()
        );
    }

    @Test
    void update_ShouldUpdateTaskDescription_WhenOnlyDescriptionIsProvided() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                null,
                "Implement JWT authentication with refresh token"
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        TaskResponseDTO response = taskService.update(project.getId(), task.getId(), request);

        assertEquals("Implement authentication", response.name());
        assertEquals(request.description(), response.description());

        verify(taskRepository, never())
                .existsByNameAndProjectAndIdNot(anyString(), any(Project.class), any(UUID.class));
    }

    @Test
    void update_ShouldUpdateTaskNameAndDescription_WhenBothAreProvided() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Implement authentication v2",
                "Implement JWT authentication with refresh token"
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        when(taskRepository.existsByNameAndProjectAndIdNot(
                request.name(), project, task.getId()
        )).thenReturn(false);

        TaskResponseDTO response = taskService.update(project.getId(), task.getId(), request);

        assertEquals(request.name(), response.name());
        assertEquals(request.description(), response.description());

        verify(taskRepository).existsByNameAndProjectAndIdNot(
                request.name(), project, task.getId()
        );
    }

    @Test
    void update_ShouldThrowConflictException_WhenTaskIsCompleted() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        task.completeTask();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "New name",
                null
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        assertThrows(ConflictException.class, () -> taskService.update(project.getId(), task.getId(), request));

        verify(taskRepository, never())
                .existsByNameAndProjectAndIdNot(anyString(), any(Project.class), any(UUID.class));
    }

    @Test
    void update_ShouldThrowConflictException_WhenTaskNameAlreadyExistsInProject() {
        Project project = createProject(user);

        Task task = Task.create(
                "Implement authentication",
                "Implement JWT authentication",
                project
        );

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO(
                "Create registration",
                null
        );

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        when(taskRepository.existsByNameAndProjectAndIdNot(
                request.name(), project, task.getId()
        )).thenReturn(true);

        assertThrows(ConflictException.class, () -> taskService.update(project.getId(), task.getId(), request));

        assertEquals("Implement authentication", task.getName());

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void update_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        when(projectRepository.findByIdAndUser(projectId, user))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.update(projectId, taskId, request));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void update_ShouldThrowResourceNotFoundException_WhenTaskDoesNotExistInProject() {
        Project project = createProject(user);
        UUID taskId = UUID.randomUUID();

        UpdateTaskRequestDTO request = new UpdateTaskRequestDTO("New name", null);

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(taskId, project))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.update(project.getId(), taskId, request));

        verify(taskRepository, never())
                .existsByNameAndProjectAndIdNot(anyString(), any(Project.class), any(UUID.class));
    }



    @Test
    void complete_ShouldCompleteTask_WhenTaskIsInProgress() {
        Project project = createProject(user);
        Task task = Task.create("Task name", "Task description", project);

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        TaskResponseDTO response = taskService.complete(project.getId(), task.getId());

        assertEquals(StatusTask.COMPLETED, response.status());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).findByIdAndProject(task.getId(), project);
    }

    @Test
    void complete_ShouldThrowConflictException_WhenTaskIsAlreadyCompleted() {
        Project project = createProject(user);
        Task task = Task.create("Task name", "Task description", project);
        task.completeTask();

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(task.getId(), project))
                .thenReturn(Optional.of(task));

        assertThrows(ConflictException.class, () -> taskService.complete(project.getId(), task.getId()));

        verify(taskRepository).findByIdAndProject(task.getId(), project);
    }

    @Test
    void complete_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.complete(projectId, taskId));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void complete_ShouldThrowResourceNotFoundException_WhenProjectBelongsToAnotherUser() {
        User anotherUser = createUser();
        Project project = createProject(anotherUser);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.complete(project.getId(), UUID.randomUUID()));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void complete_ShouldThrowResourceNotFoundException_WhenTaskDoesNotExistInProject() {
        Project project = createProject(user);
        UUID taskId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(taskRepository.findByIdAndProject(taskId, project)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> taskService.complete(project.getId(), taskId));
    }
}
