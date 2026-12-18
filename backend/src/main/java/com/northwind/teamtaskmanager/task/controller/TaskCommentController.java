package com.northwind.teamtaskmanager.task.controller;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.security.AuthenticatedUserFactory;
import com.northwind.teamtaskmanager.task.dto.CreateTaskCommentRequest;
import com.northwind.teamtaskmanager.task.dto.TaskCommentResponse;
import com.northwind.teamtaskmanager.task.service.TaskCommentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
public class TaskCommentController {

    private final TaskCommentService commentService;
    private final AuthenticatedUserFactory authenticatedUserFactory;

    public TaskCommentController(
            TaskCommentService commentService,
            AuthenticatedUserFactory authenticatedUserFactory
    ) {

        this.commentService = commentService;
        this.authenticatedUserFactory = authenticatedUserFactory;
    }

    @GetMapping
    public List<TaskCommentResponse> getComments(
            @PathVariable Long taskId,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser =
                authenticatedUserFactory.from(authentication);

        return commentService.getComments(
                taskId,
                currentUser
        );
    }

    @PostMapping
    public ResponseEntity<TaskCommentResponse> createComment(
            @PathVariable Long taskId,
            @Valid @RequestBody CreateTaskCommentRequest request,
            Authentication authentication
    ) {

        AuthenticatedUser currentUser =
                authenticatedUserFactory.from(authentication);

        TaskCommentResponse response =
                commentService.createComment(
                        taskId,
                        request,
                        currentUser
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}