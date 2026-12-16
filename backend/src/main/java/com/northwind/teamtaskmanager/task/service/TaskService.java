package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.entity.Task;
import com.northwind.teamtaskmanager.task.mapper.TaskMapper;
import com.northwind.teamtaskmanager.task.repository.TaskRepository;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskStatusRequest;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.exception.InvalidTaskStatusTransitionException;
import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;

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
    public TaskResponse createTask(CreateTaskRequest request, AuthenticatedUser currentUser) {

        requireAssigner(currentUser);

        Task task = taskMapper.toEntity(
                request,
                currentUser.userId()
        );

        Task savedTask = taskRepository.save(task);

        return taskMapper.toResponse(savedTask);
    }

    
    public List<TaskResponse> getAllTasks(
            TaskStatus status,
            String assigneeId,
            AuthenticatedUser currentUser
    ) {

        List<Task> tasks;

        if (currentUser.isAssigner()) {

            if (status != null && assigneeId != null) {
                tasks = taskRepository
                        .findByStatusAndAssigneeIdOrderByCreatedAtDesc(
                                status,
                                assigneeId
                        );

            } else if (status != null) {
                tasks = taskRepository
                        .findByStatusOrderByCreatedAtDesc(status);

            } else if (assigneeId != null) {
                tasks = taskRepository
                        .findByAssigneeIdOrderByCreatedAtDesc(assigneeId);

            } else {
                tasks = taskRepository
                        .findAllByOrderByCreatedAtDesc();
            }

        } else if (currentUser.isAssignee()) {

            if (status != null || assigneeId != null) {
                throw new AccessDeniedException(
                        "Task filtering is restricted to assigners"
                );
            }

            tasks = taskRepository
                    .findByAssigneeIdOrderByCreatedAtDesc(
                            currentUser.userId()
                    );

        } else {
            throw new AccessDeniedException(
                    "No supported application role found"
            );
        }

        return tasks.stream()
                .map(taskMapper::toResponse)
                .toList();
    }


    public TaskResponse getTaskById(
            Long id,
            AuthenticatedUser currentUser
    ) {

        Task task = findAccessibleTaskById(id, currentUser);

        return taskMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(
            Long id,
            UpdateTaskRequest request,
            AuthenticatedUser currentUser
    ) {

        requireAssigner(currentUser);

        Task task = findTaskById(id);

        taskMapper.updateEntity(task, request);

        return taskMapper.toResponse(task);
    }

    @Transactional
    public void deleteTask(
            Long id,
            AuthenticatedUser currentUser
    ) {

        requireAssigner(currentUser);

        Task task = findTaskById(id);

        taskRepository.delete(task);
    }


    @Transactional
    public TaskResponse updateTaskStatus(
            Long id,
            UpdateTaskStatusRequest request,
            AuthenticatedUser currentUser
    ) {

        Task task = findAccessibleTaskById(id, currentUser);

        TaskStatus currentStatus = task.getStatus();
        TaskStatus nextStatus = request.status();

        if (!currentStatus.canTransitionTo(nextStatus)) {
            throw new InvalidTaskStatusTransitionException(
                    currentStatus,
                    nextStatus
            );
        }

        task.setStatus(nextStatus);

        return taskMapper.toResponse(task);
    }


    private Task findTaskById(Long id) {

        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

    private void requireAssigner(AuthenticatedUser currentUser) {

        if (!currentUser.isAssigner()) {
            throw new AccessDeniedException(
                    "This operation requires the assigner role"
            );
        }
    }

    private Task findAccessibleTaskById(
            Long id,
            AuthenticatedUser currentUser
    ) {

        if (currentUser.isAssigner()) {
            return findTaskById(id);
        }

        if (currentUser.isAssignee()) {
            return taskRepository
                    .findByIdAndAssigneeId(id, currentUser.userId())
                    .orElseThrow(() -> new TaskNotFoundException(id));
        }

        throw new AccessDeniedException(
                "No supported application role found"
        );
    }
}
