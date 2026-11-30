package com.dev.gerenciador_projetos.task.service;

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
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Transactional(rollbackFor = Exception.class)
    public TaskResponseDTO create(UUID projectId, CreateTaskRequestDTO requestDTO) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        boolean taskAlreadyExists = taskRepository.existsByNameAndProject(requestDTO.name(), project);

        if (taskAlreadyExists) {
            throw new ConflictException(
                    "Task with name: " + requestDTO.name() + " already exists in this project"
            );
        }

        Task task = Task.create(
                requestDTO.name(),
                requestDTO.description(),
                project
        );

        taskRepository.save(task);

        return TaskResponseDTO.toTaskDTO(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponseDTO> findAll(UUID projectId) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        return taskRepository.findAllByProject(project)
                .stream()
                .map(TaskResponseDTO::toTaskDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponseDTO findById(UUID projectId, UUID taskId) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        return TaskResponseDTO.toTaskDTO(task);
    }

    @Transactional(rollbackFor = Exception.class)
    public TaskResponseDTO update(UUID projectId, UUID taskId, UpdateTaskRequestDTO requestDTO) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        if (task.getStatus() == StatusTask.COMPLETED) {
            throw new ConflictException("Completed tasks cannot be updated");
        }

        if (requestDTO.name() != null) {
            boolean taskNameAlreadyExists = taskRepository.existsByNameAndProjectAndIdNot(
                    requestDTO.name(),
                    project,
                    taskId
            );

            if (taskNameAlreadyExists) {
                throw new ConflictException("Task with name: " + requestDTO.name() + " already exists in this project");
            }

            task.changeName(requestDTO.name());
        }

        if (requestDTO.description() != null) {
            task.changeDescription(requestDTO.description());
        }

        return TaskResponseDTO.toTaskDTO(task);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(UUID projectId, UUID taskId) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        if (task.getStatus() == StatusTask.COMPLETED) {
            throw new ConflictException("Completed tasks cannot be deleted");
        }

        taskRepository.delete(task);
    }

    @Transactional(rollbackFor = Exception.class)
    public TaskResponseDTO complete(UUID projectId, UUID taskId) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        if (task.getStatus() == StatusTask.COMPLETED) {
            throw new ConflictException("Task is already completed");
        }

        task.completeTask();

        return TaskResponseDTO.toTaskDTO(task);
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String id = authentication.getName();

        return userRepository.findById(UUID.fromString(id)).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
