package com.northwind.teamtaskmanager.task.dto;

import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;

public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDate deadline,
        String assigneeId,
        String assigneeDisplayName,
        String createdById,
        String createdByDisplayName,
        Instant createdAt,
        boolean overdue
) {
}