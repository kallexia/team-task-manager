package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.mapper.TaskMapper;
import com.northwind.teamtaskmanager.task.repository.TaskRepository;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.exception.TaskNotFoundException;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskService(
            TaskRepository taskRepository,
            TaskMapper taskMapper) {

        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
    }

    @Transactional
    public TaskResponse createTask(
            CreateTaskRequest request,
            String createdById) {

        Task task = taskMapper.toEntity(request, createdById);

        Task savedTask = taskRepository.save(task);

        return taskMapper.toResponse(savedTask);
    }

    public List<TaskResponse> getAllTasks() {

        return taskRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    public TaskResponse getTaskById(Long id) {

        Task task = findTaskById(id);

        return taskMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(
            Long id,
            UpdateTaskRequest request) {

        Task task = findTaskById(id);

        taskMapper.updateEntity(task, request);

        return taskMapper.toResponse(task);
    }

    @Transactional
    public void deleteTask(Long id) {

        Task task = findTaskById(id);

        taskRepository.delete(task);
    }

    private Task findTaskById(Long id) {

        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }
}
