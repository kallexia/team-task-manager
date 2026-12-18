package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.entity.TaskComment;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class TaskCommentRepositoryTest {

    @Autowired
    private TaskCommentRepository commentRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EntityManager entityManager;

    private Task createTask(String title) {

        return taskRepository.saveAndFlush(
                new Task(
                        title,
                        "Test description",
                        TaskPriority.MEDIUM,
                        LocalDate.now().plusDays(7),
                        "assignee-001",
                        "assigner-001"
                )
        );
    }

    // COMMENT-REP-01
    @Test
    void shouldPersistCommentWithGeneratedIdAndTimestamp() {

        Task task = createTask("Website redesign");

        TaskComment comment = commentRepository.saveAndFlush(
                new TaskComment(
                        task,
                        "Initial design completed",
                        "assignee-001"
                )
        );

        Long commentId = comment.getId();

        entityManager.clear();

        TaskComment retrieved = commentRepository
                .findById(commentId)
                .orElseThrow();

        assertThat(retrieved.getId()).isNotNull();

        assertThat(retrieved.getTask().getId())
                .isEqualTo(task.getId());

        assertThat(retrieved.getContent())
                .isEqualTo("Initial design completed");

        assertThat(retrieved.getCreatedById())
                .isEqualTo("assignee-001");

        assertThat(retrieved.getCreatedAt()).isNotNull();
    }

    // COMMENT-REP-02
    @Test
    void shouldReturnOnlyCommentsOfRequestedTask() {

        Task firstTask = createTask("Website");
        Task secondTask = createTask("Newsletter");

        TaskComment expected = commentRepository.saveAndFlush(
                new TaskComment(
                        firstTask,
                        "Website comment",
                        "assignee-001"
                )
        );

        commentRepository.saveAndFlush(
                new TaskComment(
                        secondTask,
                        "Newsletter comment",
                        "assigner-001"
                )
        );

        entityManager.clear();

        assertThat(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(
                        firstTask.getId()))
                .extracting(TaskComment::getId)
                .containsExactly(expected.getId());
    }

    // COMMENT-REP-03
    @Test
    void shouldReturnCommentsInChronologicalOrder() {

        Task task = createTask("Website");

        TaskComment first = commentRepository.saveAndFlush(
                new TaskComment(task, "First comment", "assigner-001")
        );

        TaskComment second = commentRepository.saveAndFlush(
                new TaskComment(task, "Second comment", "assignee-001")
        );

        entityManager.createNativeQuery("""
                UPDATE task_comments
                SET created_at = CURRENT_TIMESTAMP - INTERVAL '1 day'
                WHERE id = :id
                """)
                .setParameter("id", first.getId())
                .executeUpdate();

        entityManager.clear();

        assertThat(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(task.getId()))
                .extracting(TaskComment::getId)
                .containsExactly(first.getId(), second.getId());
    }

    // COMMENT-REP-04
    @Test
    void shouldReturnEmptyListWhenTaskHasNoComments() {

        Task task = createTask("Website");

        assertThat(commentRepository
                .findByTask_IdOrderByCreatedAtAscIdAsc(task.getId()))
                .isEmpty();
    }

    // COMMENT-REP-05
    @Test
    void shouldDeleteCommentsWhenParentTaskIsDeleted() {

        Task task = createTask("Website");

        TaskComment comment = commentRepository.saveAndFlush(
                new TaskComment(task, "Test comment", "assigner-001")
        );

        Long taskId = task.getId();
        Long commentId = comment.getId();

        entityManager.clear();

        taskRepository.deleteById(taskId);
        taskRepository.flush();

        entityManager.clear();

        assertThat(commentRepository.findById(commentId))
                .isEmpty();
    }
}