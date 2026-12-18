package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.EntityManager;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class TaskStatusHistoryRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskStatusHistoryRepository historyRepository;

    @Autowired
    private EntityManager entityManager;

    private Task createTask(String title) {

        Task task = new Task(
                title,
                "Test description",
                TaskPriority.MEDIUM,
                LocalDate.now().plusDays(7),
                "assignee-001",
                "assigner-001"
        );

        return taskRepository.saveAndFlush(task);
    }

    // HIST-REP-01
    @Test
    void shouldPersistStatusHistoryEntry() {

        Task task = createTask("Test task");

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                TaskStatus.TODO,
                TaskStatus.IN_PROGRESS,
                "assignee-001"
        );

        Long historyId = historyRepository
                .saveAndFlush(history)
                .getId();

        entityManager.clear();

        TaskStatusHistory retrieved = historyRepository
                .findById(historyId)
                .orElseThrow();

        assertThat(retrieved.getId()).isNotNull();

        assertThat(retrieved.getTask().getId())
                .isEqualTo(task.getId());

        assertThat(retrieved.getPreviousStatus())
                .isEqualTo(TaskStatus.TODO);

        assertThat(retrieved.getNewStatus())
                .isEqualTo(TaskStatus.IN_PROGRESS);

        assertThat(retrieved.getChangedById())
                .isEqualTo("assignee-001");

        assertThat(retrieved.getChangedAt()).isNotNull();
    }

    // HIST-REP-02
    @Test
    void shouldReturnOnlySelectedTaskHistoryNewestFirst() {

        Task firstTask = createTask("First task");
        Task secondTask = createTask("Second task");

        TaskStatusHistory older = historyRepository.saveAndFlush(
                new TaskStatusHistory(
                        firstTask,
                        TaskStatus.TODO,
                        TaskStatus.IN_PROGRESS,
                        "assignee-001"
                )
        );

        TaskStatusHistory newer = historyRepository.saveAndFlush(
                new TaskStatusHistory(
                        firstTask,
                        TaskStatus.IN_PROGRESS,
                        TaskStatus.DONE,
                        "assigner-001"
                )
        );

        historyRepository.saveAndFlush(
                new TaskStatusHistory(
                        secondTask,
                        TaskStatus.TODO,
                        TaskStatus.IN_PROGRESS,
                        "assignee-001"
                )
        );

        entityManager.createNativeQuery(
                "UPDATE task_status_history SET changed_at = " +
                "CURRENT_TIMESTAMP - INTERVAL '1 day' " +
                "WHERE id = :id"
        )
                .setParameter("id", older.getId())
                .executeUpdate();

        entityManager.clear();

        var result = historyRepository
                .findByTask_IdOrderByChangedAtDescIdDesc(
                        firstTask.getId()
                );

        assertThat(result)
                .extracting(TaskStatusHistory::getId)
                .containsExactly(
                        newer.getId(),
                        older.getId()
                );
    }

    // HIST-REP-03
    @Test
    void shouldDeleteHistoryWhenTaskIsDeleted() {

        Task task = createTask("Task to delete");

        Long historyId = historyRepository.saveAndFlush(
                new TaskStatusHistory(
                        task,
                        TaskStatus.TODO,
                        TaskStatus.IN_PROGRESS,
                        "assignee-001"
                )
        ).getId();

        Long taskId = task.getId();

        entityManager.clear();

        taskRepository.deleteById(taskId);
        taskRepository.flush();

        entityManager.clear();

        assertThat(historyRepository.findById(historyId))
                .isEmpty();
    }
}