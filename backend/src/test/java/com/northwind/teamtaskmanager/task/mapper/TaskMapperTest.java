
package com.northwind.teamtaskmanager.task.mapper;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TaskMapperTest {

        private final TaskMapper taskMapper = new TaskMapper();

        private static final Map<String, String> DISPLAY_NAMES = Map.of(
                "assignee-001", "Test Assignee",
                "assigner-001", "Test Assigner"
        );

        @Test
        void shouldMapCreateRequestToEntity() {

        // Arrange
        LocalDate deadline = LocalDate.now().plusDays(7);

        CreateTaskRequest request = new CreateTaskRequest(
                "Prepare report",
                "Review monthly sales",
                TaskPriority.HIGH,
                deadline,
                "assignee-001"
        );

        // Act
        Task task = taskMapper.toEntity(
                request, "assigner-001");

        // Assert
        assertThat(task.getTitle()).isEqualTo(request.title());
        assertThat(task.getDescription()).isEqualTo(request.description());
        assertThat(task.getPriority()).isEqualTo(request.priority());
        assertThat(task.getDeadline()).isEqualTo(deadline);
        assertThat(task.getAssigneeId()).isEqualTo("assignee-001");
        assertThat(task.getCreatedById()).isEqualTo("assigner-001");
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(task.getId()).isNull();
        }

        @Test
        void shouldMapEntityToResponse() {

        // Arrange
        Task task = createTask(
                LocalDate.now().plusDays(7),
                TaskStatus.IN_PROGRESS);

        // Act
        TaskResponse response = taskMapper.toResponse(task, DISPLAY_NAMES);

        // Assert
        assertThat(response.id()).isEqualTo(task.getId());
        assertThat(response.title()).isEqualTo(task.getTitle());
        assertThat(response.description()).isEqualTo(task.getDescription());
        assertThat(response.status()).isEqualTo(task.getStatus());
        assertThat(response.priority()).isEqualTo(task.getPriority());
        assertThat(response.deadline()).isEqualTo(task.getDeadline());
        assertThat(response.assigneeId()).isEqualTo(task.getAssigneeId());
        assertThat(response.createdById()).isEqualTo(task.getCreatedById());
        assertThat(response.createdAt()).isEqualTo(task.getCreatedAt());
        assertThat(response.overdue()).isFalse();
        assertThat(response.assigneeDisplayName())
                .isEqualTo("Test Assignee");

        assertThat(response.createdByDisplayName())
                .isEqualTo("Test Assigner");
        }

        @Test
        void shouldUpdateOnlyEditableFields() {

        // Arrange
        Task task = createTask(
                LocalDate.now().plusDays(7),
                TaskStatus.IN_PROGRESS);

        UpdateTaskRequest request = new UpdateTaskRequest(
                "Updated title",
                "Updated description",
                TaskPriority.HIGH,
                LocalDate.now().plusDays(14),
                "assignee-002"
        );

        Long originalId = task.getId();
        var originalCreatedAt = task.getCreatedAt();

        // Act
        taskMapper.updateEntity(task, request);

        // Assert
        assertThat(task.getTitle()).isEqualTo(request.title());
        assertThat(task.getDescription()).isEqualTo(request.description());
        assertThat(task.getPriority()).isEqualTo(request.priority());
        assertThat(task.getDeadline()).isEqualTo(request.deadline());
        assertThat(task.getAssigneeId()).isEqualTo(request.assigneeId());

        assertThat(task.getId()).isEqualTo(originalId);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(task.getCreatedById()).isEqualTo("assigner-001");
        assertThat(task.getCreatedAt()).isEqualTo(originalCreatedAt);
        }

        @Test
        void shouldMarkPastDeadlineAsOverdue() {

        Task task = createTask(
                LocalDate.now().minusDays(1),
                TaskStatus.TODO);

        assertThat(taskMapper.toResponse(task, DISPLAY_NAMES).overdue())
                .isTrue();
        }

        @Test
        void shouldNotMarkTodaysDeadlineAsOverdue() {

        Task task = createTask(
                LocalDate.now(),
                TaskStatus.TODO);

        assertThat(taskMapper.toResponse(task, DISPLAY_NAMES).overdue())
                .isFalse();
        }

        @Test
        void shouldNotMarkFutureDeadlineAsOverdue() {

        Task task = createTask(
                LocalDate.now().plusDays(1),
                TaskStatus.TODO);

        assertThat(taskMapper.toResponse(task, DISPLAY_NAMES).overdue())
                .isFalse();
        }

        @Test
        void shouldNotMarkCompletedTaskAsOverdue() {

        Task task = createTask(
                LocalDate.now().minusDays(1),
                TaskStatus.DONE);

        assertThat(taskMapper.toResponse(task, DISPLAY_NAMES).overdue())
                .isFalse();
        }

        private Task createTask(
        LocalDate deadline,
        TaskStatus status) {

        Task task = new Task(
                "Test task",
                "Test description",
                TaskPriority.MEDIUM,
                deadline,
                "assignee-001",
                "assigner-001"
        );

        task.setStatus(status);

        return task;
        }

        @Test
        void shouldFallbackToUserIdsWhenDisplayNamesAreMissing() {

        Task task = createTask(
                LocalDate.now().plusDays(7),
                TaskStatus.TODO
        );

        TaskResponse response =
                taskMapper.toResponse(task, Map.of());

        assertThat(response.assigneeDisplayName())
                .isEqualTo(task.getAssigneeId());

        assertThat(response.createdByDisplayName())
                .isEqualTo(task.getCreatedById());
        }
}
