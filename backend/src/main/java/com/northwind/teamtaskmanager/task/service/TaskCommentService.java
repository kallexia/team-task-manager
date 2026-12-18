package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.task.dto.CreateTaskCommentRequest;
import com.northwind.teamtaskmanager.task.dto.TaskCommentResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.entity.TaskComment;
import com.northwind.teamtaskmanager.task.repository.TaskCommentRepository;
import com.northwind.teamtaskmanager.user.service.UserService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TaskCommentService {

    private final TaskService taskService;
    private final TaskCommentRepository commentRepository;
    private final UserService userService;

    public TaskCommentService(
            TaskService taskService,
            TaskCommentRepository commentRepository,
            UserService userService
    ) {

        this.taskService = taskService;
        this.commentRepository = commentRepository;
        this.userService = userService;
    }

    public List<TaskCommentResponse> getComments(
            Long taskId,
            AuthenticatedUser currentUser
    ) {

        taskService.findAccessibleTaskById(
                taskId,
                currentUser
        );

        List<TaskComment> comments =
                commentRepository
                        .findByTask_IdOrderByCreatedAtAscIdAsc(taskId);

        if (comments.isEmpty()) {
            return List.of();
        }

        Set<String> userIds = comments.stream()
                .map(TaskComment::getCreatedById)
                .collect(Collectors.toSet());

        Map<String, String> displayNames =
                userService.resolveDisplayNames(userIds);

        return comments.stream()
                .map(comment -> toResponse(
                        comment,
                        displayNames
                ))
                .toList();
    }

    @Transactional
    public TaskCommentResponse createComment(
            Long taskId,
            CreateTaskCommentRequest request,
            AuthenticatedUser currentUser
    ) {

        Task task = taskService.findAccessibleTaskById(
                taskId,
                currentUser
        );

        TaskComment comment = new TaskComment(
                task,
                request.content().strip(),
                currentUser.userId()
        );

        Map<String, String> displayNames =
                userService.resolveDisplayNames(
                        Set.of(currentUser.userId())
                );

        TaskComment savedComment =
                commentRepository.save(comment);

        return toResponse(savedComment, displayNames);
    }

    private TaskCommentResponse toResponse(
            TaskComment comment,
            Map<String, String> displayNames
    ) {

        return new TaskCommentResponse(
                comment.getId(),
                comment.getTask().getId(),
                comment.getContent(),
                comment.getCreatedById(),
                displayNames.getOrDefault(
                        comment.getCreatedById(),
                        "Unknown user"
                ),
                comment.getCreatedAt()
        );
    }
}