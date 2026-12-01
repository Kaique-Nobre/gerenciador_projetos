package com.dev.gerenciador_projetos.project.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO;
import com.dev.gerenciador_projetos.project.dto.UpdateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.entity.StatusProject;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.task.dto.TaskResponseDTO;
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

import static com.dev.gerenciador_projetos.project.dto.ProjectResponseDTO.toProjectDTO;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    @Transactional(rollbackFor = Exception.class)
    public ProjectResponseDTO create(CreateProjectRequestDTO requestDTO) {
        User user = getAuthenticatedUser();

        boolean existByName = projectRepository.existsByNameAndUser(requestDTO.name(), user);

        if(existByName) {
            throw new ConflictException("Project with name: " +requestDTO.name()+ " already exist");
        }

        Project project = Project.create(requestDTO.name(), requestDTO.description(), user);

        Project savedProject = projectRepository.save(project);

        return toProjectDTO(savedProject);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> findAll() {
        User user = getAuthenticatedUser();

        return projectRepository.findAllByUser(user)
                .stream()
                .map(ProjectResponseDTO::toProjectDTO)
                .toList();
    }


    @Transactional(readOnly = true)
    public ProjectResponseDTO findById(UUID id) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        return ProjectResponseDTO.toProjectDTO(project);
    }


    @Transactional(rollbackFor = Exception.class)
    public ProjectResponseDTO update(UUID id, UpdateProjectRequestDTO requestDTO) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        if (requestDTO.name() != null  && !requestDTO.name().equals(project.getName())) {

            boolean nameAlreadyExists = projectRepository.existsByNameAndUserAndIdNot(requestDTO.name(), user, id);

            if (nameAlreadyExists) {
                throw new ConflictException("Project with name: " + requestDTO.name() + " already exist");
            }

            project.changeName(requestDTO.name());
        }

        if (requestDTO.description() != null) {
            project.changeDescription(requestDTO.description());
        }

        return ProjectResponseDTO.toProjectDTO(project);
    }


    @Transactional(rollbackFor = Exception.class)
    public void delete(UUID id) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Project not found"));

        projectRepository.delete(project);
    }

    @Transactional(rollbackFor = Exception.class)
    public ProjectResponseDTO complete(UUID projectId) {
        User user = getAuthenticatedUser();

        Project project = projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        if (project.getStatus() == StatusProject.COMPLETED) {
            throw new ConflictException("Project is already completed");
        }

        boolean hasPendingTasks = taskRepository.existsByProjectAndStatusNot(
                project, StatusTask.COMPLETED
        );

        if (hasPendingTasks) {
            throw new ConflictException("Project has pending tasks");
        }

        project.completeProject();

        return ProjectResponseDTO.toProjectDTO(project);
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String id = authentication.getName();

        return userRepository.findById(UUID.fromString(id)).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
