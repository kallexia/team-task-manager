package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByOrderByCreatedAtDesc();

    List<Task> findByAssigneeIdOrderByCreatedAtDesc(String assigneeId);

    List<Task> findByStatusOrderByCreatedAtDesc(TaskStatus status);

    List<Task> findByStatusAndAssigneeIdOrderByCreatedAtDesc(TaskStatus status, String assigneeId);

    Optional<Task> findByIdAndAssigneeId(Long id, String assigneeId);

    boolean existsByIdAndAssigneeId(Long id, String assigneeId);

    @Query("""
            SELECT t FROM Task t
            WHERE (:status IS NULL OR t.status = :status)
            AND (:assigneeId IS NULL OR t.assigneeId = :assigneeId)
            AND (
                LOCATE(LOWER(:search), LOWER(t.title)) > 0
                OR LOCATE(
                    LOWER(:search),
                    LOWER(COALESCE(t.description, ''))
                ) > 0
            )
            ORDER BY t.createdAt DESC
            """)
    List<Task> searchTasks(
            @Param("status") TaskStatus status,
            @Param("assigneeId") String assigneeId,
            @Param("search") String search
    );
}
