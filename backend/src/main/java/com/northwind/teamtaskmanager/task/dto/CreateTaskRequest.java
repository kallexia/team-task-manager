package com.northwind.teamtaskmanager.task.dto;

import com.northwind.teamtaskmanager.task.enums.TaskPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateTaskRequest(

        @NotBlank
        @Size(max = 255)
        String title,

        String description,

        @NotNull
        TaskPriority priority,

        @NotNull
        LocalDate deadline,

        @NotBlank
        @Size(max = 255)
        String assigneeId

) {}
