package com.dev.gerenciador_projetos.project.entity;

import com.dev.gerenciador_projetos.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Table(name = "Projects")
public class Project {
    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @JoinColumn(name = "user_id", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    private OffsetDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    private StatusProject status;

    public static Project create(String name, String description, User user) {
        Project project = new Project();

        project.id = UUID.randomUUID();
        project.name = name;
        project.description = description;
        project.user = user;
        project.dateCreation = OffsetDateTime.now();
        project.status = StatusProject.IN_PROGRESS;

        return project;
    }

    public void updateProject(String name, String description) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.description = description;
        this.dateCreation = OffsetDateTime.now();
        this.status = StatusProject.IN_PROGRESS;
    }

    public Project completeProject(Project project) {
        project.status = StatusProject.COMPLETED;

        return project;
    }
}
