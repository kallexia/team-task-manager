package com.northwind.teamtaskmanager.task.repository;

import com.northwind.teamtaskmanager.task.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {

}
