package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.exception.InvalidTaskStatusTransitionException;
import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskStatusRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.task.mapper.TaskMapper;
import com.northwind.teamtaskmanager.task.repository.TaskRepository;
import com.northwind.teamtaskmanager.user.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

        @Mock
        private TaskRepository taskRepository;

        @Mock
        private TaskMapper taskMapper;

        @Mock
        private UserService userService;

        @InjectMocks
        private TaskService taskService;

        private static final AuthenticatedUser ASSIGNER =
                new AuthenticatedUser("assigner-001", Set.of("ROLE_ASSIGNER"));

        private static final Map<String, String> DISPLAY_NAMES = Map.of(
                "assignee-001", "Test Assignee",
                "assignee-002", "Second Assignee",
                "assigner-001", "Test Assigner"
        );

        private Task task;
        private TaskResponse taskResponse;
        private LocalDate deadline;

        @BeforeEach
        void setUp() {

        deadline = LocalDate.now().plusDays(7);

        task = new Task(
                "Test task",
                "Test description",
                TaskPriority.MEDIUM,
                deadline,
                "assignee-001",
                "assigner-001"
        );

        taskResponse = new TaskMapper().toResponse(task, DISPLAY_NAMES);

        lenient().when(userService.resolveDisplayNames(anySet())).thenReturn(DISPLAY_NAMES);
        }

        // UT-01
        @Test
        void shouldCreateTask() {

        CreateTaskRequest request = new CreateTaskRequest(
                "Test task",
                "Test description",
                TaskPriority.MEDIUM,
                deadline,
                "assignee-001"
        );

        when(taskMapper.toEntity(request, "assigner-001"))
                .thenReturn(task);

        when(taskRepository.save(task))
                .thenReturn(task);

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        TaskResponse result = taskService.createTask(
                request, ASSIGNER);

        assertThat(result).isEqualTo(taskResponse);

        verify(taskMapper).toEntity(request, "assigner-001");
        verify(taskRepository).save(task);
        verify(taskMapper).toResponse(task, DISPLAY_NAMES);
        verify(userService).validateAssignee("assignee-001");
        verify(userService).resolveDisplayNames(Set.of("assignee-001", "assigner-001"));
        }

        // UT-02`
        @Test
        void shouldReturnAllTasks() {

        when(taskRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(null, null, ASSIGNER);

        assertThat(result).containsExactly(taskResponse);

        verify(taskRepository).findAllByOrderByCreatedAtDesc();
        verifyNoMoreInteractions(taskRepository);
        }

        // UT-03
        @Test
        void shouldReturnTaskById() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        TaskResponse result = taskService.getTaskById(1L, ASSIGNER);

        assertThat(result).isEqualTo(taskResponse);

        verify(taskRepository).findById(1L);
        }

        // UT-04
        @Test
        void shouldThrowExceptionWhenTaskDoesNotExist() {

        when(taskRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(99L, ASSIGNER))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("99");

        verifyNoInteractions(taskMapper);
        }

        // UT-05
        @Test
        void shouldUpdateTask() {

        UpdateTaskRequest request = new UpdateTaskRequest(
                "Updated title",
                "Updated description",
                TaskPriority.HIGH,
                deadline,
                "assignee-002"
        );

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        doAnswer(invocation -> {
                new TaskMapper().updateEntity(task, request);
                return null;
        }).when(taskMapper).updateEntity(task, request);

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenAnswer(invocation ->
                        new TaskMapper().toResponse(task, DISPLAY_NAMES));

        TaskResponse result = taskService.updateTask(1L, request, ASSIGNER);

        assertThat(result.title()).isEqualTo("Updated title");
        assertThat(result.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(result.assigneeId()).isEqualTo("assignee-002");
        assertThat(result.assigneeDisplayName())
                .isEqualTo("Second Assignee");

        assertThat(result.createdByDisplayName())
                .isEqualTo("Test Assigner");

        verify(taskMapper).updateEntity(task, request);
        verify(taskMapper).toResponse(task, DISPLAY_NAMES);
        verify(userService).validateAssignee("assignee-002");
        verify(userService).resolveDisplayNames(
                Set.of("assignee-002", "assigner-001"));
        }

        // UT-06
        @Test
        void shouldDeleteTask() {

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1L, ASSIGNER);

        verify(taskRepository).findById(1L);
        verify(taskRepository).delete(task);
        verifyNoInteractions(taskMapper);
        }

        // UT-07
        @Test
        void shouldUpdateTaskStatusWhenTransitionIsValid() {

        UpdateTaskStatusRequest request =
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenAnswer(invocation ->
                        new TaskMapper().toResponse(task, DISPLAY_NAMES));

        TaskResponse result =
                taskService.updateTaskStatus(1L, request, ASSIGNER);

        assertThat(task.getStatus())
                .isEqualTo(TaskStatus.IN_PROGRESS);

        assertThat(result.status())
                .isEqualTo(TaskStatus.IN_PROGRESS);

        verify(taskMapper).toResponse(task, DISPLAY_NAMES);
        }

        // UT-08
        @Test
        void shouldRejectInvalidStatusTransition() {

        UpdateTaskStatusRequest request =
                new UpdateTaskStatusRequest(TaskStatus.DONE);

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        assertThatThrownBy(() ->
                taskService.updateTaskStatus(1L, request, ASSIGNER))
                .isInstanceOf(
                        InvalidTaskStatusTransitionException.class);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);

        verify(taskRepository, never()).save(any(Task.class));
        verifyNoInteractions(taskMapper);
        }

        // UT-09
        @Test
        void shouldFilterTasksByStatus() {

        when(taskRepository
                .findByStatusOrderByCreatedAtDesc(TaskStatus.TODO))
                .thenReturn(List.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(TaskStatus.TODO, null, ASSIGNER);

        assertThat(result).containsExactly(taskResponse);

        verify(taskRepository)
                .findByStatusOrderByCreatedAtDesc(TaskStatus.TODO);

        verifyNoMoreInteractions(taskRepository);
        }

        // UT-10
        @Test
        void shouldFilterTasksByAssignee() {

        when(taskRepository
                .findByAssigneeIdOrderByCreatedAtDesc("assignee-001"))
                .thenReturn(List.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(null, "assignee-001", ASSIGNER);

        assertThat(result).containsExactly(taskResponse);

        verify(taskRepository)
                .findByAssigneeIdOrderByCreatedAtDesc("assignee-001");

        verifyNoMoreInteractions(taskRepository);
        }

        // UT-11
        @Test
        void shouldFilterTasksByStatusAndAssignee() {

        when(taskRepository
                .findByStatusAndAssigneeIdOrderByCreatedAtDesc(
                        TaskStatus.TODO, "assignee-001"))
                .thenReturn(List.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(
                        TaskStatus.TODO, "assignee-001", ASSIGNER);

        assertThat(result).containsExactly(taskResponse);

        verify(taskRepository)
                .findByStatusAndAssigneeIdOrderByCreatedAtDesc(
                        TaskStatus.TODO, "assignee-001");

        verifyNoMoreInteractions(taskRepository);
        }

        // UT-12
        @Test
        void shouldReturnEmptyListWhenNoTasksExist() {

        when(taskRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of());

        List<TaskResponse> result =
                taskService.getAllTasks(null, null, ASSIGNER);

        assertThat(result).isEmpty();

        verifyNoInteractions(taskMapper);
        verifyNoInteractions(userService);
        }

        // UT-13
        @Test
        void shouldResolveDisplayNamesOnceForMultipleTasks() {

        Task secondTask = new Task(
                "Second task",
                "Second description",
                TaskPriority.HIGH,
                deadline,
                "assignee-002",
                "assigner-001"
        );

        when(taskRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(task, secondTask));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        TaskResponse secondResponse =
                new TaskMapper().toResponse(
                        secondTask, DISPLAY_NAMES);

        when(taskMapper.toResponse(secondTask, DISPLAY_NAMES))
                .thenReturn(secondResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(null, null, ASSIGNER);

        assertThat(result)
                .containsExactly(taskResponse, secondResponse);

        verify(userService, times(1)).resolveDisplayNames(
                Set.of(
                        "assignee-001",
                        "assignee-002",
                        "assigner-001"
                )
        );

        verifyNoMoreInteractions(userService);
        }
}
