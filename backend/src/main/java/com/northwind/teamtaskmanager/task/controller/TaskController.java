package com.northwind.teamtaskmanager.task.controller;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.service.TaskService;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskStatusRequest;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.security.AuthenticatedUserFactory;
import org.springframework.security.core.Authentication;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final AuthenticatedUserFactory authenticatedUserFactory;

    public TaskController(
            TaskService taskService,
            AuthenticatedUserFactory authenticatedUserFactory
    ) {
        this.taskService = taskService;
        this.authenticatedUserFactory = authenticatedUserFactory;
    }

    
    @GetMapping
    public List<TaskResponse> getAllTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) String assigneeId,
            @RequestParam(required = false) String search,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser =
                authenticatedUserFactory.from(authentication);

        return taskService.getAllTasks(
                status,
                assigneeId,
                search,
                currentUser
        );
    }


    @GetMapping("/{id}")
    public TaskResponse getTaskById(
            @PathVariable Long id,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser = authenticatedUserFactory.from(authentication);

        return taskService.getTaskById(id, currentUser);
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody CreateTaskRequest request,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser = authenticatedUserFactory.from(authentication);

        TaskResponse response =
                taskService.createTask(request, currentUser);

        URI location = URI.create(
                "/api/tasks/" + response.id()
        );

        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser = authenticatedUserFactory.from(authentication);

        return taskService.updateTask(
                id,
                request,
                currentUser
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser = authenticatedUserFactory.from(authentication);

        taskService.deleteTask(id, currentUser);

        return ResponseEntity.noContent().build();
    }


    @PatchMapping("/{id}/status")
    public TaskResponse updateTaskStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskStatusRequest request,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser = authenticatedUserFactory.from(authentication);

        return taskService.updateTaskStatus(
                id,
                request,
                currentUser
        );
    }

}
