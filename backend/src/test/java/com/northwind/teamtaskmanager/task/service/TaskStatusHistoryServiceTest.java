package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.task.mapper.TaskMapper;
import com.northwind.teamtaskmanager.task.repository.TaskRepository;
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;
import com.northwind.teamtaskmanager.user.service.UserService;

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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskStatusHistoryServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private TaskStatusHistoryRepository historyRepository;

    @Mock
    private UserService userService;

    @Mock
    private Task task;

    private TaskStatusHistoryService historyService;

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
                historyRepository,
                taskMapper,
                userService
        );

        historyService = new TaskStatusHistoryService(
                taskService,
                historyRepository,
                userService
        );
    }

    // HIST-SVC-01
    @Test
    void shouldAllowAssignerToReadTaskHistory() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                TaskStatus.TODO,
                TaskStatus.IN_PROGRESS,
                "assignee-001"
        );

        when(historyRepository
                .findByTask_IdOrderByChangedAtDescIdDesc(1L))
                .thenReturn(List.of(history));

        when(userService.resolveDisplayNames(
                Set.of("assignee-001")))
                .thenReturn(Map.of(
                        "assignee-001", "Test Assignee"
                ));

        var result = historyService.getHistory(1L, ASSIGNER);

        assertThat(result).hasSize(1);

        var entry = result.getFirst();

        assertThat(entry.taskId()).isEqualTo(1L);

        assertThat(entry.previousStatus())
                .isEqualTo(TaskStatus.TODO);

        assertThat(entry.newStatus())
                .isEqualTo(TaskStatus.IN_PROGRESS);

        assertThat(entry.changedById())
                .isEqualTo("assignee-001");

        assertThat(entry.changedByDisplayName())
                .isEqualTo("Test Assignee");
    }

    // HIST-SVC-02
    @Test
    void shouldAllowAssigneeToReadOwnTaskHistory() {

        when(taskRepository.findByIdAndAssigneeId(
                1L, "assignee-001"))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                TaskStatus.TODO,
                TaskStatus.IN_PROGRESS,
                "assigner-001"
        );

        when(historyRepository
                .findByTask_IdOrderByChangedAtDescIdDesc(1L))
                .thenReturn(List.of(history));

        when(userService.resolveDisplayNames(
                Set.of("assigner-001")))
                .thenReturn(Map.of(
                        "assigner-001", "Test Assigner"
                ));

        var result = historyService.getHistory(1L, ASSIGNEE);

        assertThat(result).hasSize(1);

        assertThat(result.getFirst().changedByDisplayName())
                .isEqualTo("Test Assigner");

        verify(taskRepository)
                .findByIdAndAssigneeId(1L, "assignee-001");
    }

    // HIST-SVC-03
    @Test
    void shouldRejectAssigneeReadingAnotherUsersHistory() {

        when(taskRepository.findByIdAndAssigneeId(
                2L, "assignee-001"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                historyService.getHistory(2L, ASSIGNEE))
                .isInstanceOf(TaskNotFoundException.class);

        verifyNoInteractions(historyRepository, userService);
    }

    // HIST-SVC-04
    @Test
    void shouldRejectHistoryForNonexistentTask() {

        when(taskRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                historyService.getHistory(99L, ASSIGNER))
                .isInstanceOf(TaskNotFoundException.class);

        verifyNoInteractions(historyRepository, userService);
    }

    // HIST-SVC-05
    @Test
    void shouldReturnEmptyHistoryWithoutCallingKeycloak() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(historyRepository
                .findByTask_IdOrderByChangedAtDescIdDesc(1L))
                .thenReturn(List.of());

        assertThat(historyService.getHistory(1L, ASSIGNER))
                .isEmpty();

        verifyNoInteractions(userService);
    }

    // HIST-SVC-06
    @Test
    void shouldRejectUserWithoutSupportedApplicationRole() {

        assertThatThrownBy(() ->
                historyService.getHistory(1L, OTHER_USER))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(
                taskRepository,
                historyRepository,
                userService
        );
    }

    // HIST-SVC-07
    @Test
    void shouldUseFallbackNameWhenUserDoesNotExist() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(task.getId()).thenReturn(1L);

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                TaskStatus.TODO,
                TaskStatus.IN_PROGRESS,
                "deleted-user"
        );

        when(historyRepository
                .findByTask_IdOrderByChangedAtDescIdDesc(1L))
                .thenReturn(List.of(history));

        when(userService.resolveDisplayNames(
                Set.of("deleted-user")))
                .thenReturn(Map.of());

        var result = historyService.getHistory(1L, ASSIGNER);

        assertThat(result).hasSize(1);

        assertThat(result.getFirst().changedByDisplayName())
                .isEqualTo("Unknown user");
    }
}