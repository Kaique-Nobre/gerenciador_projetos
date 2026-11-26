package com.dev.gerenciador_projetos.task.entity;

import com.dev.gerenciador_projetos.project.entity.Project;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Table(name = "Tasks")
public class Task {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    private OffsetDateTime finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTask status;

    @JoinColumn(name = "project_id", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY)
    private Project project;

    public static Task create(String name, String description, Project project) {
        Task task = new Task();

        task.id = UUID.randomUUID();
        task.name = name;
        task.description = description;
        task.createdAt = OffsetDateTime.now();
        task.status = StatusTask.IN_PROGRESS;
        task.project = project;

        return task;
    }

    public void changeName(String name) {
        this.name = name;
    }

    public void changeDescription(String descritpion) {
        this.description = descritpion;
    }

    public void completeTask() {
        this.status = StatusTask.COMPLETED;
        this.finishedAt = OffsetDateTime.now();
    }

}
