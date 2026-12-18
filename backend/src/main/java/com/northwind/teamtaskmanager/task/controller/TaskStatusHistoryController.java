package com.northwind.teamtaskmanager.task.controller;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.security.AuthenticatedUserFactory;
import com.northwind.teamtaskmanager.task.dto.TaskStatusHistoryResponse;
import com.northwind.teamtaskmanager.task.service.TaskStatusHistoryService;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks/{taskId}/status-history")
public class TaskStatusHistoryController {

    private final TaskStatusHistoryService historyService;
    private final AuthenticatedUserFactory authenticatedUserFactory;

    public TaskStatusHistoryController(
            TaskStatusHistoryService historyService,
            AuthenticatedUserFactory authenticatedUserFactory
    ) {
        this.historyService = historyService;
        this.authenticatedUserFactory = authenticatedUserFactory;
    }

    @GetMapping
    public List<TaskStatusHistoryResponse> getHistory(
            @PathVariable Long taskId,
            Authentication authentication
    ) {
        AuthenticatedUser currentUser =
                authenticatedUserFactory.from(authentication);

        return historyService.getHistory(taskId, currentUser);
    }
}