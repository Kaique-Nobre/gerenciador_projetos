package com.dev.gerenciador_projetos.project.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.ResourceNotFoundException;
import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.project.repository.ProjectRepository;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Transactional(rollbackFor = Exception.class)
    public void create(CreateProjectRequestDTO requestDTO) {
        User user = getAuthenticatedUser();

        boolean existByName = projectRepository.existsByNameAndUser(requestDTO.name(), user);

        if(existByName) {
            throw new ConflictException("Project with name: " +requestDTO.name()+ " already exist");
        }

        Project project = Project.create(requestDTO.name(), requestDTO.description(), user);

        projectRepository.save(project);
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String id = authentication.getName();

        return userRepository.findById(UUID.fromString(id)).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
