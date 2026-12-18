package com.northwind.teamtaskmanager.task.entity;

import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "task_status_history")
public class TaskStatusHistory {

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

    @Enumerated(EnumType.STRING)
    @Column(
            name = "previous_status",
            nullable = false,
            length = 20,
            updatable = false
    )
    private TaskStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "new_status",
            nullable = false,
            length = 20,
            updatable = false
    )
    private TaskStatus newStatus;

    @Column(
            name = "changed_by_id",
            nullable = false,
            length = 255,
            updatable = false
    )
    private String changedById;

    @Column(
            name = "changed_at",
            nullable = false,
            updatable = false
    )
    private Instant changedAt;

    protected TaskStatusHistory() {
    }

    public TaskStatusHistory(
            Task task,
            TaskStatus previousStatus,
            TaskStatus newStatus,
            String changedById
    ) {

        this.task = task;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedById = changedById;
    }

    @PrePersist
    protected void onCreate() {
        this.changedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Task getTask() {
        return task;
    }

    public TaskStatus getPreviousStatus() {
        return previousStatus;
    }

    public TaskStatus getNewStatus() {
        return newStatus;
    }

    public String getChangedById() {
        return changedById;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}