package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.TaskComment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskCommentRepository
        extends JpaRepository<TaskComment, Long> {

    List<TaskComment> findByTask_IdOrderByCreatedAtAscIdAsc(
            Long taskId
    );
}