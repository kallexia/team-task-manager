
package com.northwind.teamtaskmanager.task.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EntityManager entityManager;

    private Task createTask(
            String title,
            String assigneeId,
            TaskStatus status) {

        Task task = new Task(
                title,
                "Test description",
                TaskPriority.MEDIUM,
                LocalDate.now().plusDays(7),
                assigneeId,
                "assigner-001"
        );

        task.setStatus(status);

        return taskRepository.saveAndFlush(task);
    }

    @Test
    void shouldPersistTaskWithGeneratedIdAndDefaultValues() {

        // Arrange
        Task task = new Task(
                "Implement REST API",
                "Create task management endpoints",
                TaskPriority.HIGH,
                LocalDate.now().plusDays(7),
                "assignee-001",
                "assigner-001"
        );

        // Act
        Task savedTask = taskRepository.saveAndFlush(task);

        Long taskId = savedTask.getId();

        entityManager.clear();

        Task retrievedTask = taskRepository.findById(taskId)
                .orElseThrow();

        // Assert
        assertThat(retrievedTask.getId()).isNotNull();
        assertThat(retrievedTask.getTitle())
                .isEqualTo("Implement REST API");
        assertThat(retrievedTask.getStatus())
                .isEqualTo(TaskStatus.TODO);
        assertThat(retrievedTask.getPriority())
                .isEqualTo(TaskPriority.HIGH);
        assertThat(retrievedTask.getCreatedAt()).isNotNull();
        assertThat(retrievedTask.getAssigneeId())
                .isEqualTo("assignee-001");
        assertThat(retrievedTask.getCreatedById())
                .isEqualTo("assigner-001");
    }

    @Test
    void shouldUpdateTask() {

        Task task = createTask(
                "Original title",
                "assignee-001",
                TaskStatus.TODO
        );

        task.setTitle("Updated title");
        task.setPriority(TaskPriority.HIGH);

        taskRepository.saveAndFlush(task);
        entityManager.clear();

        Task updatedTask = taskRepository
                .findById(task.getId())
                .orElseThrow();

        assertThat(updatedTask.getTitle())
                .isEqualTo("Updated title");

        assertThat(updatedTask.getPriority())
                .isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void shouldDeleteTask() {

        Task task = createTask(
                "Task to delete",
                "assignee-001",
                TaskStatus.TODO
        );

        Long taskId = task.getId();

        taskRepository.deleteById(taskId);
        taskRepository.flush();
        entityManager.clear();

        assertThat(taskRepository.findById(taskId))
                .isEmpty();
    }

    @Test
    void shouldReturnOnlyTasksAssignedToSpecificUser() {

        Task firstTask = createTask(
                "Task A", "assignee-001", TaskStatus.TODO);

        Task secondTask = createTask(
                "Task B", "assignee-001", TaskStatus.IN_PROGRESS);

        createTask(
                "Task C", "assignee-002", TaskStatus.TODO);

        entityManager.clear();

        var tasks = taskRepository
                .findByAssigneeIdOrderByCreatedAtDesc("assignee-001");

        assertThat(tasks)
                .extracting(Task::getId)
                .containsExactlyInAnyOrder(
                        firstTask.getId(),
                        secondTask.getId()
                );
    }

    @Test
    void shouldReturnOnlyTasksWithRequestedStatus() {

        Task expectedTask = createTask(
                "Task A", "assignee-001", TaskStatus.IN_PROGRESS);

        createTask(
                "Task B", "assignee-001", TaskStatus.TODO);

        createTask(
                "Task C", "assignee-002", TaskStatus.DONE);

        entityManager.clear();

        var tasks = taskRepository
                .findByStatusOrderByCreatedAtDesc(
                        TaskStatus.IN_PROGRESS);

        assertThat(tasks)
                .extracting(Task::getId)
                .containsExactly(expectedTask.getId());
    }

    @Test
    void shouldFilterTasksByStatusAndAssignee() {

        Task expectedTask = createTask(
                "Task A", "assignee-001", TaskStatus.TODO);

        createTask(
                "Task B", "assignee-001", TaskStatus.DONE);

        createTask(
                "Task C", "assignee-002", TaskStatus.TODO);

        entityManager.clear();

        var tasks = taskRepository
                .findByStatusAndAssigneeIdOrderByCreatedAtDesc(
                        TaskStatus.TODO,
                        "assignee-001"
                );

        assertThat(tasks)
                .extracting(Task::getId)
                .containsExactly(expectedTask.getId());
    }

    @Test
    void shouldReturnTasksOrderedByCreationDateDescending() {

        Task olderTask = createTask(
                "Older task", "assignee-001", TaskStatus.TODO);

        Task newerTask = createTask(
                "Newer task", "assignee-001", TaskStatus.TODO);

        entityManager.createNativeQuery(
                "UPDATE tasks SET created_at = " +
                "CURRENT_TIMESTAMP - INTERVAL '1 day' " +
                "WHERE id = :id")
                .setParameter("id", olderTask.getId())
                .executeUpdate();

        entityManager.clear();

        var tasks = taskRepository
                .findAllByOrderByCreatedAtDesc();

        assertThat(tasks)
                .extracting(Task::getId)
                .containsExactly(
                        newerTask.getId(),
                        olderTask.getId()
                );
    }

    @Test
    void shouldFindTaskOnlyForMatchingAssignee() {

        Task task = createTask(
                "Assigned task",
                "assignee-001",
                TaskStatus.TODO
        );

        entityManager.clear();

        assertThat(taskRepository.findByIdAndAssigneeId(
                task.getId(), "assignee-001"))
                .isPresent();

        assertThat(taskRepository.findByIdAndAssigneeId(
                task.getId(), "assignee-002"))
                .isEmpty();
    }   
    
    @Test
    void shouldCheckTaskOwnershipCorrectly() {

        Task task = createTask(
                "Assigned task",
                "assignee-001",
                TaskStatus.TODO
        );

        entityManager.clear();

        assertThat(taskRepository.existsByIdAndAssigneeId(
                task.getId(), "assignee-001"))
                .isTrue();

        assertThat(taskRepository.existsByIdAndAssigneeId(
                task.getId(), "assignee-002"))
                .isFalse();
    }
}
