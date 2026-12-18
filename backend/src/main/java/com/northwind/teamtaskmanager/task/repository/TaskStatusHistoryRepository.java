package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskStatusHistoryRepository
        extends JpaRepository<TaskStatusHistory, Long> {

    List<TaskStatusHistory>
        findByTask_IdOrderByChangedAtDescIdDesc(Long taskId);

}