package com.dev.gerenciador_projetos.project.entity;

import com.dev.gerenciador_projetos.task.entity.Task;
import com.dev.gerenciador_projetos.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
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

    @OneToMany(
            mappedBy = "project",
            cascade = CascadeType.REMOVE
    )
    private List<Task> tasks = new ArrayList<>();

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

    public void changeName(String name) {
        this.name = name;
    }

    public void changeDescription(String descritpion) {
        this.description = descritpion;
    }

    public Project completeProject(Project project) {
        project.status = StatusProject.COMPLETED;

        return project;
    }
}
