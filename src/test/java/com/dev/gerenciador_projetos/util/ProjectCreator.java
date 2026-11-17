package com.dev.gerenciador_projetos.util;

import com.dev.gerenciador_projetos.project.dto.CreateProjectRequestDTO;
import com.dev.gerenciador_projetos.project.entity.Project;
import com.dev.gerenciador_projetos.user.entity.User;

public class ProjectCreator {
    public static CreateProjectRequestDTO createProjectDTO() {
        return new CreateProjectRequestDTO("project", "");
    }

    public static Project createProject(User user) {
        return Project.create("project", "", user);
    }
}
