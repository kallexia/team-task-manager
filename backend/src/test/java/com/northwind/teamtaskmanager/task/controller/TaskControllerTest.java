
package com.northwind.teamtaskmanager.task.controller;

import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.security.AuthenticatedUserFactory;
import com.northwind.teamtaskmanager.exception.GlobalExceptionHandler;
import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.exception.InvalidTaskStatusTransitionException;

import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskStatusRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;

import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.task.service.TaskService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;


import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, AuthenticatedUserFactory.class})
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    private static final AuthenticatedUser ASSIGNER = new AuthenticatedUser("assigner-001", Set.of("ROLE_ASSIGNER"));

    private JwtAuthenticationToken authentication;
    private TaskResponse taskResponse;
    private String validRequestBody;

    @BeforeEach
    void setUp() {
                taskResponse = new TaskResponse(
                1L,
                "Test task",
                "Test description",
                TaskStatus.TODO,
                TaskPriority.MEDIUM,
                LocalDate.of(2027, 1, 15),
                "assignee-001",
                "Test Assignee",
                "assigner-001",
                "Test Assigner",
                Instant.parse("2026-12-14T10:00:00Z"),
                false
        );

        validRequestBody = """
                {
                    "title": "Test task",
                    "description": "Test description",
                    "priority": "MEDIUM",
                    "deadline": "2027-01-15",
                    "assigneeId": "assignee-001"
                }
                """;

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("assigner-001")
                .build();

        authentication = new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_ASSIGNER")));
    }

    // CT-01
    @Test
    void shouldReturnAllTasks() throws Exception {

        when(taskService.getAllTasks(null, null, null, ASSIGNER))
                .thenReturn(List.of(taskResponse));

        mockMvc.perform(get("/api/tasks").principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Test task"))
                .andExpect(jsonPath("$[0].status").value("TODO"));
    }

    // CT-02
    @Test
    void shouldReturnTaskById() throws Exception {

        when(taskService.getTaskById(1L, ASSIGNER))
                .thenReturn(taskResponse);

        mockMvc.perform(get("/api/tasks/1").principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Test task"))
                .andExpect(jsonPath("$.overdue").value(false));
    }

    // CT-03
    @Test
    void shouldCreateTask() throws Exception {

        when(taskService.createTask(
                any(CreateTaskRequest.class),
                eq(ASSIGNER)))
                .thenReturn(taskResponse);

        mockMvc.perform(post("/api/tasks").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/tasks/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("TODO"));

        verify(taskService).createTask(
                any(CreateTaskRequest.class),
                eq(ASSIGNER));
    }

    // CT-04
    @Test
    void shouldUpdateTask() throws Exception {

        when(taskService.updateTask(
                eq(1L), any(UpdateTaskRequest.class), eq(ASSIGNER)))
                .thenReturn(taskResponse);

        mockMvc.perform(put("/api/tasks/1").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(taskService).updateTask(
                eq(1L), any(UpdateTaskRequest.class), eq(ASSIGNER));
    }

    // CT-05
    @Test
    void shouldDeleteTask() throws Exception {

        mockMvc.perform(delete("/api/tasks/1").principal(authentication))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(taskService).deleteTask(1L, ASSIGNER);
    }

    // CT-06
    @Test
    void shouldUpdateTaskStatus() throws Exception {

        TaskResponse updatedResponse = new TaskResponse(
                taskResponse.id(),
                taskResponse.title(),
                taskResponse.description(),
                TaskStatus.IN_PROGRESS,
                taskResponse.priority(),
                taskResponse.deadline(),
                taskResponse.assigneeId(),
                taskResponse.assigneeDisplayName(),
                taskResponse.createdById(),
                taskResponse.createdByDisplayName(),
                taskResponse.createdAt(),
                false
        );

        when(taskService.updateTaskStatus(
                eq(1L), any(UpdateTaskStatusRequest.class), eq(ASSIGNER)))
                .thenReturn(updatedResponse);

        mockMvc.perform(patch("/api/tasks/1/status").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PROGRESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(taskService).updateTaskStatus(
                1L,
                new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS), ASSIGNER);
    }

    // CT-07
    @Test
    void shouldFilterTasksByStatus() throws Exception {

        when(taskService.getAllTasks(TaskStatus.TODO, null, null, ASSIGNER))
                .thenReturn(List.of(taskResponse));

        mockMvc.perform(get("/api/tasks").principal(authentication)
                        .param("status", "TODO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("TODO"));

        verify(taskService).getAllTasks(TaskStatus.TODO, null, null, ASSIGNER);
    }

    // CT-08
    @Test
    void shouldFilterTasksByAssignee() throws Exception {

        when(taskService.getAllTasks(null, "assignee-001", null,ASSIGNER))
                .thenReturn(List.of(taskResponse));

        mockMvc.perform(get("/api/tasks").principal(authentication)
                        .param("assigneeId", "assignee-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assigneeId")
                        .value("assignee-001"));

        verify(taskService).getAllTasks(null, "assignee-001", null,ASSIGNER);
    }

    // CT-09
    @Test
    void shouldFilterTasksByStatusAndAssignee() throws Exception {

        when(taskService.getAllTasks(
                TaskStatus.TODO, "assignee-001", null, ASSIGNER))
                .thenReturn(List.of(taskResponse));

        mockMvc.perform(get("/api/tasks").principal(authentication)
                        .param("status", "TODO")
                        .param("assigneeId", "assignee-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(taskService).getAllTasks(
                TaskStatus.TODO, "assignee-001", null, ASSIGNER);
    }

    // CT-10
    @Test
    void shouldReturnNotFoundWhenTaskDoesNotExist()
            throws Exception {

        when(taskService.getTaskById(99L, ASSIGNER))
                .thenThrow(new TaskNotFoundException(99L));

        mockMvc.perform(get("/api/tasks/99").principal(authentication))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Task Not Found"));
    }

    // CT-11
    @Test
    void shouldReturnConflictForInvalidStatusTransition()
            throws Exception {

        when(taskService.updateTaskStatus(
                eq(1L), any(UpdateTaskStatusRequest.class), eq(ASSIGNER)))
                .thenThrow(new InvalidTaskStatusTransitionException(
                        TaskStatus.TODO, TaskStatus.DONE));

        mockMvc.perform(patch("/api/tasks/1/status").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Invalid Status Transition"));
    }

    // CT-12
    @Test
    void shouldRejectBlankTitle() throws Exception {

        String invalidRequest = validRequestBody.replace(
                "\"Test task\"", "\"\"");

        mockMvc.perform(post("/api/tasks").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(taskService);
    }

    // CT-13
    @Test
    void shouldRejectMissingPriority() throws Exception {

        String invalidRequest = """
                {
                    "title": "Test task",
                    "deadline": "2027-01-15",
                    "assigneeId": "assignee-001"
                }
                """;

        mockMvc.perform(post("/api/tasks").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.priority").exists());

        verifyNoInteractions(taskService);
    }

    // CT-14
    @Test
    void shouldRejectInvalidStatusParameter() throws Exception {

        mockMvc.perform(get("/api/tasks").principal(authentication)
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid Request Parameter"));

        verifyNoInteractions(taskService);
    }

    // CT-15
    @Test
    void shouldRejectMalformedJson() throws Exception {

        mockMvc.perform(post("/api/tasks").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid Request Body"));

        verifyNoInteractions(taskService);
    }

    // CT-16
    @Test
    void shouldRejectMissingStatus() throws Exception {

        mockMvc.perform(patch("/api/tasks/1/status").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").exists());

        verifyNoInteractions(taskService);
    }
}
