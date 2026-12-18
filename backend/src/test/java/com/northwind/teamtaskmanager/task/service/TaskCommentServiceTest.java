package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.task.dto.CreateTaskCommentRequest;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.entity.TaskComment;
import com.northwind.teamtaskmanager.task.mapper.TaskMapper;
import com.northwind.teamtaskmanager.task.repository.TaskRepository;
import com.northwind.teamtaskmanager.task.repository.TaskCommentRepository;
import com.northwind.teamtaskmanager.user.service.UserService;
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskCommentServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private TaskCommentRepository commentRepository;

    @Mock
        private TaskStatusHistoryRepository statusHistoryRepository;

    @Mock
    private UserService userService;

    @Mock
    private Task task;

    private TaskCommentService commentService;

    private static final AuthenticatedUser ASSIGNER =
            new AuthenticatedUser(
                    "assigner-001",
                    Set.of("ROLE_ASSIGNER")
            );

    private static final AuthenticatedUser ASSIGNEE =
            new AuthenticatedUser(
                    "assignee-001",
                    Set.of("ROLE_ASSIGNEE")
            );

    private static final AuthenticatedUser OTHER_USER =
            new AuthenticatedUser(
                    "other-user",
                    Set.of()
            );

    @BeforeEach
    void setUp() {

        TaskService taskService = new TaskService(
                taskRepository,
                statusHistoryRepository,
                taskMapper,
                userService
        );

        commentService = new TaskCommentService(
                taskService,
                commentRepository,
                userService
        );
    }

    // COMMENT-SVC-01
    @Test
    void shouldAllowAssignerToReadTaskComments() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        TaskComment comment = new TaskComment(
                task,
                "Test comment",
                "assignee-001"
        );

        when(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(1L))
                .thenReturn(List.of(comment));

        when(userService.resolveDisplayNames(
                Set.of("assignee-001")))
                .thenReturn(
                        Map.of("assignee-001", "Test Assignee")
                );

        var result = commentService.getComments(1L, ASSIGNER);

        assertThat(result).hasSize(1);

        assertThat(result.getFirst().content())
                .isEqualTo("Test comment");

        assertThat(result.getFirst().createdByDisplayName())
                .isEqualTo("Test Assignee");
    }

    // COMMENT-SVC-02
    @Test
    void shouldAllowAssigneeToReadOwnTaskComments() {

        when(taskRepository.findByIdAndAssigneeId(
                1L, "assignee-001"))
                .thenReturn(Optional.of(task));

        when(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(1L))
                .thenReturn(List.of());

        assertThat(commentService.getComments(1L, ASSIGNEE))
                .isEmpty();

        verify(taskRepository)
                .findByIdAndAssigneeId(1L, "assignee-001");

        verifyNoInteractions(userService);
    }

    // COMMENT-SVC-03
    @Test
    void shouldRejectAssigneeReadingAnotherUsersComments() {

        when(taskRepository.findByIdAndAssigneeId(
                2L, "assignee-001"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                commentService.getComments(2L, ASSIGNEE))
                .isInstanceOf(TaskNotFoundException.class);

        verifyNoInteractions(commentRepository, userService);
    }

    // COMMENT-SVC-04
    @Test
    void shouldCreateCommentUsingAuthenticatedUserIdentity() {

        when(taskRepository.findByIdAndAssigneeId(
                1L, "assignee-001"))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        when(userService.resolveDisplayNames(
                Set.of("assignee-001")))
                .thenReturn(
                        Map.of("assignee-001", "Test Assignee")
                );

        when(commentRepository.save(any(TaskComment.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        var response = commentService.createComment(
                1L,
                new CreateTaskCommentRequest("  Design completed  "),
                ASSIGNEE
        );

        assertThat(response.content())
                .isEqualTo("Design completed");

        assertThat(response.createdById())
                .isEqualTo("assignee-001");

        assertThat(response.createdByDisplayName())
                .isEqualTo("Test Assignee");

        verify(commentRepository)
                .save(argThat(comment ->
                        comment.getTask() == task &&
                        comment.getContent().equals("Design completed") &&
                        comment.getCreatedById().equals("assignee-001")
                ));
    }

    // COMMENT-SVC-05
    @Test
    void shouldAllowAssignerToCommentOnTask() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        when(userService.resolveDisplayNames(
                Set.of("assigner-001")))
                .thenReturn(
                        Map.of("assigner-001", "Test Assigner")
                );

        when(commentRepository.save(any(TaskComment.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        var response = commentService.createComment(
                1L,
                new CreateTaskCommentRequest("Review completed"),
                ASSIGNER
        );

        assertThat(response.createdById())
                .isEqualTo("assigner-001");
    }

    // COMMENT-SVC-06
    @Test
    void shouldRejectAssigneeCommentingOnAnotherUsersTask() {

        when(taskRepository.findByIdAndAssigneeId(
                2L, "assignee-001"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                commentService.createComment(
                        2L,
                        new CreateTaskCommentRequest("Test comment"),
                        ASSIGNEE
                ))
                .isInstanceOf(TaskNotFoundException.class);

        verifyNoInteractions(commentRepository, userService);
    }

    // COMMENT-SVC-07
    @Test
    void shouldRejectCommentsForNonexistentTask() {

        when(taskRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                commentService.getComments(99L, ASSIGNER))
                .isInstanceOf(TaskNotFoundException.class);

        verifyNoInteractions(commentRepository, userService);
    }

    // COMMENT-SVC-08
    @Test
    void shouldRejectUserWithoutSupportedApplicationRole() {

        assertThatThrownBy(() ->
                commentService.getComments(1L, OTHER_USER))
                .isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(() ->
                commentService.createComment(
                        1L,
                        new CreateTaskCommentRequest("Test"),
                        OTHER_USER
                ))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(
                taskRepository,
                commentRepository,
                userService
        );
    }

    // COMMENT-SVC-09
    @Test
    void shouldReturnEmptyListWithoutCallingKeycloak() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(1L))
                .thenReturn(List.of());

        assertThat(commentService.getComments(1L, ASSIGNER))
                .isEmpty();

        verifyNoInteractions(userService);
    }
}