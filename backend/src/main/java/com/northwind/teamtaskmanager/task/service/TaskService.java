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
import com.northwind.teamtaskmanager.user.service.UserService;
import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;

import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskStatusHistoryRepository statusHistoryRepository;
    private final TaskMapper taskMapper;
    private final UserService userService;

    public TaskService(
            TaskRepository taskRepository,
            TaskStatusHistoryRepository statusHistoryRepository,
            TaskMapper taskMapper,
            UserService userService) {

        this.taskRepository = taskRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.taskMapper = taskMapper;
        this.userService = userService;
    }

    @Transactional
    public TaskResponse createTask(
        CreateTaskRequest request,
        AuthenticatedUser currentUser
    ) {

        requireAssigner(currentUser);

        userService.validateAssignee(request.assigneeId());

        Task task = taskMapper.toEntity(
                request,
                currentUser.userId()
        );

        Task savedTask = taskRepository.save(task);

        return toTaskResponse(savedTask);
    }

    
    public List<TaskResponse> getAllTasks(
            TaskStatus status,
            String assigneeId,
            String search,
            AuthenticatedUser currentUser
    ) {

        List<Task> tasks;

        String normalizedSearch = search == null
            ? null
            : search.strip();

        boolean hasSearch = normalizedSearch != null
                && !normalizedSearch.isEmpty();

        if (currentUser.isAssigner()) {
            if (hasSearch) {
                tasks = taskRepository.searchTasks(
                        status,
                        assigneeId,
                        normalizedSearch
                );
            } else if (status != null && assigneeId != null) {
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

            if (hasSearch) {
                tasks = taskRepository.searchTasks(
                        null,
                        currentUser.userId(),
                        normalizedSearch
                );
            } else {
                tasks = taskRepository
                        .findByAssigneeIdOrderByCreatedAtDesc(
                                currentUser.userId()
                        );
            }

        } else {
            throw new AccessDeniedException(
                    "No supported application role found"
            );
        }

        return toTaskResponses(tasks);
    }


    public TaskResponse getTaskById(
            Long id,
            AuthenticatedUser currentUser
    ) {
        return toTaskResponse(
                findAccessibleTaskById(id, currentUser)
        );
    }

    @Transactional
    public TaskResponse updateTask(
        Long id,
        UpdateTaskRequest request,
        AuthenticatedUser currentUser
    ) {

        requireAssigner(currentUser);

        Task task = findTaskById(id);

        userService.validateAssignee(request.assigneeId());

        taskMapper.updateEntity(task, request);

        return toTaskResponse(task);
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

        if (currentStatus == nextStatus) {
            return toTaskResponse(task);
        }

        task.setStatus(nextStatus);

        TaskStatusHistory history = new TaskStatusHistory(
                task,
                currentStatus,
                nextStatus,
                currentUser.userId()
        );

        statusHistoryRepository.save(history);

        return toTaskResponse(task);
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

    Task findAccessibleTaskById(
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

    private Map<String, String> resolveTaskUserNames(
            List<Task> tasks
    ) {
        Set<String> userIds = new HashSet<>();

        for (Task task : tasks) {
            userIds.add(task.getAssigneeId());
            userIds.add(task.getCreatedById());
        }

        return userService.resolveDisplayNames(userIds);
    }

    private TaskResponse toTaskResponse(Task task) {

        Map<String, String> displayNames =
                resolveTaskUserNames(List.of(task));

        return taskMapper.toResponse(task, displayNames);
    }

    private List<TaskResponse> toTaskResponses(
            List<Task> tasks
    ) {
        if (tasks.isEmpty()) {
            return List.of();
        }

        Map<String, String> displayNames =
                resolveTaskUserNames(tasks);

        return tasks.stream()
                .map(task -> taskMapper.toResponse(
                        task,
                        displayNames
                ))
                .toList();
    }
}
