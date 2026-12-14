package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByOrderByCreatedAtDesc();

    List<Task> findByAssigneeIdOrderByCreatedAtDesc(String assigneeId);

    List<Task> findByStatusOrderByCreatedAtDesc(TaskStatus status);

    List<Task> findByStatusAndAssigneeIdOrderByCreatedAtDesc(TaskStatus status, String assigneeId);

    Optional<Task> findByIdAndAssigneeId(Long id, String assigneeId);

    boolean existsByIdAndAssigneeId(Long id, String assigneeId);
}
