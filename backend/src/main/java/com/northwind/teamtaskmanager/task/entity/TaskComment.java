package com.northwind.teamtaskmanager.task.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "task_comments")
public class TaskComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "task_id",
            nullable = false,
            updatable = false
    )
    private Task task;

    @Column(nullable = false, length = 2000, updatable = false)
    private String content;

    @Column(
            name = "created_by_id",
            nullable = false,
            length = 255,
            updatable = false
    )
    private String createdById;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected TaskComment() {
    }

    public TaskComment(
            Task task,
            String content,
            String createdById
    ) {
        this.task = task;
        this.content = content;
        this.createdById = createdById;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Task getTask() {
        return task;
    }

    public String getContent() {
        return content;
    }

    public String getCreatedById() {
        return createdById;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}