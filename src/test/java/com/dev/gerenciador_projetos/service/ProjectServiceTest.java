package com.dev.gerenciador_projetos.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.project.service.ProjectService;
import com.dev.gerenciador_projetos.task.entity.StatusTask;
import com.dev.gerenciador_projetos.task.repository.TaskRepository;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static com.dev.gerenciador_projetos.util.ProjectCreator.createProjectDTO;
import static com.dev.gerenciador_projetos.util.UserCreator.createUser;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {
    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private ProjectService projectService;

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

        when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void create_ShouldCreateProject_WhenSuccessfully() throws Exception{
        CreateProjectRequestDTO request = createProjectDTO();

        Project project = Project.create(request.name(), request.description(), user);

        when(projectRepository.existsByNameAndUser(request.name(), user)).thenReturn(false);

        when(projectRepository.save(any(Project.class))).thenReturn(project);

        projectService.create(request);

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);

        verify(projectRepository).save(captor.capture());

        Project projectCaptured = captor.getValue();

        assertEquals(project.getName(), projectCaptured.getName());
        assertEquals(user.getEmail(), project.getUser().getEmail());

        verify(projectRepository).save(any(Project.class));

    }

    @Test
    void create_shouldThrowConflictException_WhenProjectAlreadyExists() {
        CreateProjectRequestDTO request = createProjectDTO();

        when(projectRepository.existsByNameAndUser(request.name(), user)).thenReturn(true);

        assertThrows(ConflictException.class, () -> projectService.create(request));

        verify(projectRepository, never()).save(any(Project.class));
    }



    @Test
    void findAll_ShouldReturnUserProjects_WhenSuccessfully() {
        Project project1 = createProject(user);
        Project project2 = Project.create("Another project", "Another description", user);

        when(projectRepository.findAllByUser(user))
                .thenReturn(List.of(project1, project2));

        List<ProjectResponseDTO> response = projectService.findAll();

        assertEquals(2, response.size());
        assertEquals(project1.getName(), response.get(0).name());
        assertEquals(project2.getName(), response.get(1).name());

        verify(userRepository).findById(user.getId());
        verify(projectRepository).findAllByUser(user);
    }

    @Test
    void findAll_ShouldReturnEmptyList_WhenUserHasNoProjects() {
        when(projectRepository.findAllByUser(user))
                .thenReturn(List.of());

        List<ProjectResponseDTO> response = projectService.findAll();

        assertTrue(response.isEmpty());

        verify(projectRepository).findAllByUser(user);
    }

    @Test
    void findAll_ShouldThrowResourceNotFound_WhenUserDoesNotExist() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.findAll()
        );

        verify(projectRepository, never()).findAllByUser(any());
    }



    @Test
    void findById_ShouldReturnProject_WhenProjectExists() throws Exception{
        Project project = createProject(user);

        when(projectRepository.findByIdAndUser(project.getId(), user))
                .thenReturn(Optional.of(project));

        ProjectResponseDTO response = projectService.findById(project.getId());

        assertNotNull(response);
        assertEquals(project.getId(), response.id());
        assertEquals(project.getName(), response.name());
        assertEquals(project.getDescription(), response.description());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
    }

    @Test
    void findById_ShouldThrowResourceNotFound_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.findById(projectId));

        verify(projectRepository).findByIdAndUser(projectId, user);
    }



    @Test
    void update_ShouldUpdateProject_WhenSuccessfully() {
        Project project = createProject(user);

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("New project name", "New description");

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(projectRepository.existsByNameAndUserAndIdNot(request.name(), user, project.getId())).thenReturn(false);

        ProjectResponseDTO response = projectService.update(project.getId(), request);

        assertEquals(request.name(), response.name());
        assertEquals(request.description(), response.description());

        verify(projectRepository).existsByNameAndUserAndIdNot(request.name(), user, project.getId());
    }

    @Test
    void update_ShouldUpdateOnlyDescription_WhenNameIsNull() {
        Project project = createProject(user);
        String originalName = project.getName();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(null, "Updated description");

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        ProjectResponseDTO response = projectService.update(project.getId(), request);

        assertEquals(originalName, response.name());
        assertEquals(request.description(), response.description());

        verify(projectRepository, never()).existsByNameAndUserAndIdNot(any(), any(), any());
    }

    @Test
    void update_ShouldUpdateOnlyName_WhenDescriptionIsNull() {
        Project project = createProject(user);
        String originalDescription = project.getDescription();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("Updated name", null);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(projectRepository.existsByNameAndUserAndIdNot(request.name(), user, project.getId())).thenReturn(false);

        ProjectResponseDTO response = projectService.update(project.getId(), request);

        assertEquals(request.name(), response.name());
        assertEquals(originalDescription, response.description());
    }

    @Test
    void update_ShouldKeepSameName_WhenNameIsNotChanged() {
        Project project = createProject(user);

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO(project.getName(), "Updated description");

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        ProjectResponseDTO response = projectService.update(project.getId(), request);

        assertEquals(project.getName(), response.name());
        assertEquals(request.description(), response.description());

        verify(projectRepository, never()).existsByNameAndUserAndIdNot(any(), any(), any());
    }

    @Test
    void update_ShouldThrowConflictException_WhenNameAlreadyExists() {
        Project project = createProject(user);

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("Existing project", "New description");

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(projectRepository.existsByNameAndUserAndIdNot(request.name(), user, project.getId())).thenReturn(true);

        assertThrows(ConflictException.class, () -> projectService.update(project.getId(), request));

        assertEquals("project", project.getName());
        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void update_ShouldThrowResourceNotFound_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("New name", "New description");

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.update(projectId, request));

        verify(projectRepository, never()).existsByNameAndUserAndIdNot(any(), any(), any());
    }


    @Test
    void update_ShouldThrowResourceNotFound_WhenProjectBelongsToAnotherUser() {
        UUID projectId = UUID.randomUUID();

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO("New name", "New description");

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.update(projectId, request));
    }



    @Test
    void delete_ShouldDeleteProject_WhenProjectBelongsToAuthenticatedUser() {
        Project project = createProject(user);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        projectService.delete(project.getId());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(projectRepository).delete(project);
    }

    @Test
    void delete_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.delete(projectId));

        verify(projectRepository, never()).delete(any(Project.class));
    }

    @Test
    void delete_ShouldThrowResourceNotFoundException_WhenProjectBelongsToAnotherUser() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.delete(projectId));

        verify(projectRepository, never()).delete(any(Project.class));
    }



    @Test
    void complete_ShouldCompleteProject_WhenAllTasksAreCompleted() {
        Project project = createProject(user);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(taskRepository.existsByProjectAndStatusNot(project, StatusTask.COMPLETED)).thenReturn(false);

        ProjectResponseDTO response = projectService.complete(project.getId());

        assertEquals(StatusProject.COMPLETED, response.status());
        assertEquals(StatusProject.COMPLETED, project.getStatus());

        verify(projectRepository).findByIdAndUser(project.getId(), user);
        verify(taskRepository).existsByProjectAndStatusNot(project, StatusTask.COMPLETED);
    }

    @Test
    void complete_ShouldThrowConflictException_WhenProjectHasPendingTasks() {
        Project project = createProject(user);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        when(taskRepository.existsByProjectAndStatusNot(project, StatusTask.COMPLETED)).thenReturn(true);

        assertThrows(ConflictException.class, () -> projectService.complete(project.getId()));

        assertEquals(StatusProject.IN_PROGRESS, project.getStatus());

        verify(taskRepository).existsByProjectAndStatusNot(project, StatusTask.COMPLETED);
    }

    @Test
    void complete_ShouldThrowConflictException_WhenProjectIsAlreadyCompleted() {
        Project project = createProject(user);
        project.completeProject();

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.of(project));

        assertThrows(ConflictException.class, () -> projectService.complete(project.getId()));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void complete_ShouldThrowResourceNotFoundException_WhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.findByIdAndUser(projectId, user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.complete(projectId));

        verifyNoInteractions(taskRepository);
    }

    @Test
    void complete_ShouldThrowResourceNotFoundException_WhenProjectBelongsToAnotherUser() {
        User anotherUser = createUser();
        Project project = createProject(anotherUser);

        when(projectRepository.findByIdAndUser(project.getId(), user)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.complete(project.getId()));

        verifyNoInteractions(taskRepository);
    }
}
