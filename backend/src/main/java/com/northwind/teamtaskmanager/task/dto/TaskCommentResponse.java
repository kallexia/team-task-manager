package com.northwind.teamtaskmanager.task.dto;

import java.time.Instant;

public record TaskCommentResponse(

        Long id,
        Long taskId,
        String content,
        String createdById,
        String createdByDisplayName,
        Instant createdAt

) {
}