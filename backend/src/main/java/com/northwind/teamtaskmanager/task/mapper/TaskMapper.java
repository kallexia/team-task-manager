package com.northwind.teamtaskmanager.task.mapper;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;

import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class TaskMapper {

    public Task toEntity(
            CreateTaskRequest request,
            String createdById) {

        return new Task(
                request.title(),
                request.description(),
                request.priority(),
                request.deadline(),
                request.assigneeId(),
                createdById
        );
    }

    public TaskResponse toResponse(Task task) {

        boolean overdue =
                task.getDeadline().isBefore(LocalDate.now())
                && task.getStatus() != TaskStatus.DONE;

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDeadline(),
                task.getAssigneeId(),
                task.getCreatedById(),
                task.getCreatedAt(),
                overdue
        );
    }

    public void updateEntity(
            Task task,
            UpdateTaskRequest request) {

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDeadline(request.deadline());
        task.setAssigneeId(request.assigneeId());
    }
}
