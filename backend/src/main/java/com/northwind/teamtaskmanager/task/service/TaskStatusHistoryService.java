package com.northwind.teamtaskmanager.task.service;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.task.dto.TaskStatusHistoryResponse;
import com.northwind.teamtaskmanager.task.entity.TaskStatusHistory;
import com.northwind.teamtaskmanager.task.repository.TaskStatusHistoryRepository;
import com.northwind.teamtaskmanager.user.service.UserService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TaskStatusHistoryService {

    private final TaskService taskService;

    private final TaskStatusHistoryRepository historyRepository;

    private final UserService userService;

    public TaskStatusHistoryService(
            TaskService taskService,
            TaskStatusHistoryRepository historyRepository,
            UserService userService
    ) {

        this.taskService = taskService;
        this.historyRepository = historyRepository;
        this.userService = userService;
    }

    public List<TaskStatusHistoryResponse> getHistory(
            Long taskId,
            AuthenticatedUser currentUser
    ) {

        taskService.findAccessibleTaskById(
                taskId,
                currentUser
        );

        List<TaskStatusHistory> history =
                historyRepository
                        .findByTask_IdOrderByChangedAtDescIdDesc(taskId);

        if (history.isEmpty()) {
            return List.of();
        }

        Set<String> userIds = history.stream()
                .map(TaskStatusHistory::getChangedById)
                .collect(Collectors.toSet());

        Map<String, String> displayNames =
                userService.resolveDisplayNames(userIds);

        return history.stream()
                .map(entry -> new TaskStatusHistoryResponse(
                        entry.getId(),
                        entry.getTask().getId(),
                        entry.getPreviousStatus(),
                        entry.getNewStatus(),
                        entry.getChangedById(),
                        displayNames.getOrDefault(
                                entry.getChangedById(),
                                "Unknown user"
                        ),
                        entry.getChangedAt()
                ))
                .toList();
    }
}