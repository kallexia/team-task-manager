package com.northwind.teamtaskmanager.task.dto;

import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateTaskStatusRequest(

        @NotNull
        TaskStatus status

) {}
