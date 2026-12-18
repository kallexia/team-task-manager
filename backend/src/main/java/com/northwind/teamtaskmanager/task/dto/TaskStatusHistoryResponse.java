package com.northwind.teamtaskmanager.task.dto;

import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import java.time.Instant;

public record TaskStatusHistoryResponse(

        Long id,
        Long taskId,
        TaskStatus previousStatus,
        TaskStatus newStatus,
        String changedById,
        String changedByDisplayName,
        Instant changedAt

) {
}