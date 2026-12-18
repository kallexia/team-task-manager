package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.exception.InvalidAssigneeException;
import com.northwind.teamtaskmanager.exception.KeycloakUnavailableException;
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
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;
import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private UserService userService;

    @Mock
    private TaskStatusHistoryRepository statusHistoryRepository;

    @InjectMocks
    private TaskService taskService;

    private static final AuthenticatedUser ASSIGNER =
                new AuthenticatedUser("assigner-001", Set.of("ROLE_ASSIGNER"));

    private static final AuthenticatedUser ASSIGNEE_1 =
                new AuthenticatedUser("assignee-001", Set.of("ROLE_ASSIGNEE"));
    private static final AuthenticatedUser ASSIGNEE_2 =
                new AuthenticatedUser("assignee-002", Set.of("ROLE_ASSIGNEE"));
    private static final Map<String, String> DISPLAY_NAMES = Map.of(
                "assignee-001", "Test Assignee", "assignee-002", "Second Assignee",
                "assigner-001", "Test Assigner");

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
        verify(userService).validateAssignee("assignee-001");
        verify(userService).resolveDisplayNames(Set.of("assignee-001", "assigner-001"));
        verify(taskMapper).toResponse(task, DISPLAY_NAMES);
        }

        // UT-02
        @Test
        void shouldReturnAllTasks() {

        when(taskRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        List<TaskResponse> result =
                taskService.getAllTasks(null, null, null, ASSIGNER);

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
        assertThat(result.assigneeDisplayName()).isEqualTo("Second Assignee");
        verify(userService).validateAssignee("assignee-002");
        verify(userService).resolveDisplayNames(Set.of("assignee-002", "assigner-001"));

        verify(taskMapper).updateEntity(task, request);
        verify(taskMapper).toResponse(task, DISPLAY_NAMES);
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
                taskService.getAllTasks(TaskStatus.TODO,null, null, ASSIGNER);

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
                taskService.getAllTasks(null, "assignee-001", null,ASSIGNER);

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
                        TaskStatus.TODO, "assignee-001", null, ASSIGNER);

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
                taskService.getAllTasks(null, null, null, ASSIGNER);

        assertThat(result).isEmpty();

        verifyNoInteractions(taskMapper, userService);
        }

        // UT-13
        @Test
        void shouldResolveDisplayNamesOnceForMultipleTasks() {
        Task second = new Task("Second task", "Description", TaskPriority.HIGH,
                deadline, "assignee-002", "assigner-001");
        TaskResponse secondResponse = new TaskMapper().toResponse(second, DISPLAY_NAMES);
        when(taskRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(task, second));
        when(taskMapper.toResponse(task, DISPLAY_NAMES)).thenReturn(taskResponse);
        when(taskMapper.toResponse(second, DISPLAY_NAMES)).thenReturn(secondResponse);

        assertThat(taskService.getAllTasks(null,null, null, ASSIGNER))
                .containsExactly(taskResponse, secondResponse);
        verify(userService).resolveDisplayNames(Set.of("assignee-001", "assignee-002", "assigner-001"));
        verifyNoMoreInteractions(userService);
        }

        // OWN-01
        @Test
        void shouldReturnOnlyTasksAssignedToAuthenticatedAssignee() {
        when(taskRepository.findByAssigneeIdOrderByCreatedAtDesc("assignee-001"))
                .thenReturn(List.of(task));
        when(taskMapper.toResponse(task, DISPLAY_NAMES)).thenReturn(taskResponse);
        assertThat(taskService.getAllTasks(null, null, null, ASSIGNEE_1)).containsExactly(taskResponse);
        verify(taskRepository).findByAssigneeIdOrderByCreatedAtDesc("assignee-001");
        verifyNoMoreInteractions(taskRepository);
        }

        // OWN-02
        @Test
        void shouldAllowAssigneeToReadOwnTask() {
        when(taskRepository.findByIdAndAssigneeId(1L, "assignee-001")).thenReturn(Optional.of(task));
        when(taskMapper.toResponse(task, DISPLAY_NAMES)).thenReturn(taskResponse);
        assertThat(taskService.getTaskById(1L, ASSIGNEE_1)).isEqualTo(taskResponse);
        verify(taskRepository).findByIdAndAssigneeId(1L, "assignee-001");
        verifyNoMoreInteractions(taskRepository);
        }

        // OWN-03
        @Test
        void shouldRejectAssigneeReadingAnotherUsersTask() {
        when(taskRepository.findByIdAndAssigneeId(1L, "assignee-002")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> taskService.getTaskById(1L, ASSIGNEE_2))
                .isInstanceOf(TaskNotFoundException.class);
        verify(taskRepository).findByIdAndAssigneeId(1L, "assignee-002");
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(taskMapper, userService);
        }

        // OWN-04
        @Test
        void shouldAllowAssigneeToUpdateOwnTaskStatus() {
        when(taskRepository.findByIdAndAssigneeId(1L, "assignee-001")).thenReturn(Optional.of(task));
        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenAnswer(invocation -> new TaskMapper().toResponse(task, DISPLAY_NAMES));
        TaskResponse result = taskService.updateTaskStatus(1L,
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS), ASSIGNEE_1);
        assertThat(result.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(taskRepository).findByIdAndAssigneeId(1L, "assignee-001");
        verifyNoMoreInteractions(taskRepository);
        }

        // OWN-05
        @Test
        void shouldRejectAssigneeUpdatingAnotherUsersTaskStatus() {
        when(taskRepository.findByIdAndAssigneeId(1L, "assignee-002")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> taskService.updateTaskStatus(1L,
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS), ASSIGNEE_2))
                .isInstanceOf(TaskNotFoundException.class);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        verify(taskRepository).findByIdAndAssigneeId(1L, "assignee-002");
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(taskMapper, userService);
        verifyNoInteractions(statusHistoryRepository);
        }

        // OWN-06
        @Test
        void shouldRejectAssigneeUsingStatusFilter() {
        assertThatThrownBy(() -> taskService.getAllTasks(TaskStatus.TODO, null, null, ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-07
        @Test
        void shouldRejectAssigneeUsingAssigneeFilter() {
        assertThatThrownBy(() -> taskService.getAllTasks(null,  "assignee-002", null, ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-08
        @Test
        void shouldRejectAssigneeUsingCombinedFilter() {
        assertThatThrownBy(() -> taskService.getAllTasks(TaskStatus.TODO, "assignee-002", null, ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-09
        @Test
        void shouldRejectAssigneeCreatingTask() {
        assertThatThrownBy(() -> taskService.createTask(new CreateTaskRequest("Task", "Description", TaskPriority.MEDIUM, deadline, "assignee-002"), ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-10
        @Test
        void shouldRejectAssigneeEditingTask() {
        assertThatThrownBy(() -> taskService.updateTask(1L, new UpdateTaskRequest("Task", "Description", TaskPriority.MEDIUM, deadline, "assignee-002"), ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-11
        @Test
        void shouldRejectAssigneeDeletingTask() {
        assertThatThrownBy(() -> taskService.deleteTask(1L, ASSIGNEE_1))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(taskRepository, taskMapper, userService);
        }

        // OWN-12
        @Test
        void shouldEnforceOwnershipAfterReassignment() {
        UpdateTaskRequest request = new UpdateTaskRequest("Updated title", "Description",
                TaskPriority.HIGH, deadline, "assignee-002");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        doAnswer(invocation -> {
                new TaskMapper().updateEntity(task, request);
                return null;
        }).when(taskMapper).updateEntity(task, request);
        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenAnswer(invocation -> new TaskMapper().toResponse(task, DISPLAY_NAMES));
        when(taskRepository.findByIdAndAssigneeId(eq(1L), anyString()))
                .thenAnswer(invocation -> task.getAssigneeId().equals(invocation.getArgument(1))
                        ? Optional.of(task) : Optional.empty());

        assertThat(taskService.updateTask(1L, request, ASSIGNER).assigneeId()).isEqualTo("assignee-002");
        assertThatThrownBy(() -> taskService.getTaskById(1L, ASSIGNEE_1))
                .isInstanceOf(TaskNotFoundException.class);
        assertThat(taskService.getTaskById(1L, ASSIGNEE_2).assigneeId()).isEqualTo("assignee-002");
        assertThatThrownBy(() -> taskService.updateTaskStatus(1L,
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS), ASSIGNEE_1))
                .isInstanceOf(TaskNotFoundException.class);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        verify(userService).validateAssignee("assignee-002");
        verify(taskRepository).findById(1L);
        verify(taskRepository, times(2)).findByIdAndAssigneeId(1L, "assignee-001");
        verify(taskRepository).findByIdAndAssigneeId(1L, "assignee-002");
        verifyNoMoreInteractions(taskRepository);
        }

        // VAL-01
        @Test
        void shouldRejectCreationWithInvalidAssignee() {
        var request = new CreateTaskRequest("Task", "Description", TaskPriority.MEDIUM,
                deadline, "invalid-user");
        doThrow(new InvalidAssigneeException("invalid-user"))
                .when(userService).validateAssignee("invalid-user");
        assertThatThrownBy(() -> taskService.createTask(request, ASSIGNER))
                .isInstanceOf(InvalidAssigneeException.class);
        verify(userService).validateAssignee("invalid-user");
        verifyNoMoreInteractions(userService);
        verifyNoInteractions(taskRepository, taskMapper);
        }

        // VAL-02
        @Test
        void shouldRejectUpdateWithInvalidAssigneeWithoutMutation() {
        var request = new UpdateTaskRequest("Changed", "Changed", TaskPriority.HIGH,
                deadline.plusDays(1), "invalid-user");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        doThrow(new InvalidAssigneeException("invalid-user"))
                .when(userService).validateAssignee("invalid-user");
        assertThatThrownBy(() -> taskService.updateTask(1L, request, ASSIGNER))
                .isInstanceOf(InvalidAssigneeException.class);
        assertThat(new TaskMapper().toResponse(task, DISPLAY_NAMES)).isEqualTo(taskResponse);
        verify(taskRepository).findById(1L);
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(taskMapper);
        verify(userService).validateAssignee("invalid-user");
        verifyNoMoreInteractions(userService);
        }

        // VAL-03
        @Test
        void shouldRejectCreationWhenIdentityProviderIsUnavailable() {
        var request = new CreateTaskRequest("Task", "Description", TaskPriority.MEDIUM,
                deadline, "assignee-001");
        doThrow(new KeycloakUnavailableException("Unavailable"))
                .when(userService).validateAssignee("assignee-001");
        assertThatThrownBy(() -> taskService.createTask(request, ASSIGNER))
                .isInstanceOf(KeycloakUnavailableException.class);
        verifyNoInteractions(taskRepository, taskMapper);
        verify(userService).validateAssignee("assignee-001");
        verifyNoMoreInteractions(userService);
        }

        // VAL-04
        @Test
        void shouldRejectUpdateWhenIdentityProviderIsUnavailable() {
                var request = new UpdateTaskRequest("Changed", "Changed", TaskPriority.HIGH,
                        deadline, "assignee-002");
                when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
                doThrow(new KeycloakUnavailableException("Unavailable"))
                        .when(userService).validateAssignee("assignee-002");
                assertThatThrownBy(() -> taskService.updateTask(1L, request, ASSIGNER))
                        .isInstanceOf(KeycloakUnavailableException.class);
                assertThat(new TaskMapper().toResponse(task, DISPLAY_NAMES)).isEqualTo(taskResponse);
                verify(taskRepository).findById(1L);
                verifyNoMoreInteractions(taskRepository);
                verifyNoInteractions(taskMapper);
                verify(userService).validateAssignee("assignee-002");
                verifyNoMoreInteractions(userService);
        }

        // VAL-05
        @Test
        void shouldRecordHistoryWhenStatusChanges() {
        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        taskService.updateTaskStatus(
                1L,
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS),
                ASSIGNER
        );

        ArgumentCaptor<TaskStatusHistory> captor =
                ArgumentCaptor.forClass(TaskStatusHistory.class);

        verify(statusHistoryRepository).save(captor.capture());

        TaskStatusHistory history = captor.getValue();

        assertThat(history.getTask()).isEqualTo(task);
        assertThat(history.getPreviousStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(history.getNewStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(history.getChangedById()).isEqualTo(ASSIGNER.userId());
        }

        // VAL-06
        @Test
        void shouldNotRecordHistoryWhenStatusRemainsUnchanged() {
        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponse(task, DISPLAY_NAMES))
                .thenReturn(taskResponse);

        taskService.updateTaskStatus(
                1L,
                new UpdateTaskStatusRequest(TaskStatus.TODO),
                ASSIGNER
        );

        verifyNoInteractions(statusHistoryRepository);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        }

        // VAL-07
        @Test
        void shouldNotRecordHistoryForInvalidStatusTransition() {
        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.updateTaskStatus(
                1L,
                new UpdateTaskStatusRequest(TaskStatus.DONE),
                ASSIGNER
        )).isInstanceOf(InvalidTaskStatusTransitionException.class);

        verifyNoInteractions(statusHistoryRepository);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        }
}
