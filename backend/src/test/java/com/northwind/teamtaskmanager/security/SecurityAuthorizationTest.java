package com.northwind.teamtaskmanager.security;

import com.northwind.teamtaskmanager.exception.GlobalExceptionHandler;
import com.northwind.teamtaskmanager.task.controller.TaskController;
import com.northwind.teamtaskmanager.task.service.TaskService;
import com.northwind.teamtaskmanager.user.controller.UserController;
import com.northwind.teamtaskmanager.user.service.UserService;
import com.northwind.teamtaskmanager.task.dto.CreateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskRequest;
import com.northwind.teamtaskmanager.task.dto.UpdateTaskStatusRequest;
import com.northwind.teamtaskmanager.task.dto.TaskResponse;
import com.northwind.teamtaskmanager.task.enums.TaskStatus;
import com.northwind.teamtaskmanager.task.enums.TaskPriority;
import com.northwind.teamtaskmanager.user.dto.UserResponse;
import com.northwind.teamtaskmanager.task.controller.TaskStatusHistoryController;
import com.northwind.teamtaskmanager.task.service.TaskStatusHistoryService;
import com.northwind.teamtaskmanager.task.dto.TaskStatusHistoryResponse;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import java.time.LocalDate;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        TaskController.class,
        TaskStatusHistoryController.class,
        UserController.class
})
@Import({
        SecurityConfig.class,
        KeycloakJwtAuthenticationConverter.class,
        AuthenticatedUserFactory.class,
        GlobalExceptionHandler.class
})
class SecurityAuthorizationTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private TaskService taskService;

        @MockitoBean
        private TaskStatusHistoryService historyService;

        @MockitoBean
        private UserService userService;

        @MockitoBean
        private JwtDecoder jwtDecoder;

        private static final AuthenticatedUser ASSIGNER =
        new AuthenticatedUser(
                "assigner-001",
                Set.of("ROLE_ASSIGNER")
        );

        private static final AuthenticatedUser ASSIGNEE =
                new AuthenticatedUser(
                        "assignee-001",
                        Set.of("ROLE_ASSIGNEE")
                );

        private static final LocalDate DEADLINE =
                LocalDate.now().plusDays(7);

        private void mockJwt(
                String token,
                String userId,
                List<String> roles
        ) {
        Jwt jwt = Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .subject(userId)
                .claim("realm_access", Map.of("roles", roles))
                .build();

        when(jwtDecoder.decode(token)).thenReturn(jwt);
        }

        private TaskResponse createTaskResponse(TaskStatus status) {
        return new TaskResponse(
                1L,
                "Test task",
                "Test description",
                status,
                TaskPriority.MEDIUM,
                DEADLINE,
                "assignee-001",
                "Test Assignee",
                "assigner-001",
                "Test Assigner",
                Instant.parse("2026-12-16T10:00:00Z"),
                false
        );
        }

        private String createTaskRequestBody() {
        return """
                {
                        "title": "Test task",
                        "description": "Test description",
                        "priority": "MEDIUM",
                        "deadline": "%s",
                        "assigneeId": "assignee-001"
                }
                """.formatted(DEADLINE);
        }

        // SEC-01
        @Test
        void shouldRejectUnauthenticatedTaskRequest() throws Exception {

        // Act & Assert
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
        }

        // SEC-02
        @Test
        void shouldRejectInvalidBearerToken() throws Exception {

        // Arrange
        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException("Invalid JWT"));

        // Act & Assert
        mockMvc.perform(get("/api/tasks")
                .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
        }

        // SEC-03
        @Test
        void shouldAllowAssignerToGetTasks() throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        when(taskService.getAllTasks(
                null, null, null,
                new AuthenticatedUser(
                        "assigner-001", Set.of("ROLE_ASSIGNER"))))
                .thenReturn(List.of());

        // Act & Assert
        mockMvc.perform(get("/api/tasks")
                .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(taskService).getAllTasks(
                null, null, null,
                new AuthenticatedUser(
                        "assigner-001", Set.of("ROLE_ASSIGNER")));
        }

        // SEC-04
        @Test
        void shouldAllowAssigneeToGetTasks() throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        when(taskService.getAllTasks(
                null, null, null,
                new AuthenticatedUser(
                        "assignee-001", Set.of("ROLE_ASSIGNEE"))))
                .thenReturn(List.of());

        // Act & Assert
        mockMvc.perform(get("/api/tasks")
                .header("Authorization", "Bearer assignee-token"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(taskService).getAllTasks(
                null, null, null,
                new AuthenticatedUser(
                        "assignee-001", Set.of("ROLE_ASSIGNEE")));
        }

        // SEC-05
        @Test
        void shouldRejectUserWithoutApplicationRoles() throws Exception {

        // Arrange
        mockJwt("other-token", "other-user-001",
                List.of("offline_access", "uma_authorization"));

        // Act & Assert
        mockMvc.perform(get("/api/tasks")
                .header("Authorization", "Bearer other-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService);
        }

        // SEC-06
        @Test
        void shouldRejectAssigneeCreatingTask() throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        // Act & Assert
        mockMvc.perform(post("/api/tasks")
                .header("Authorization", "Bearer assignee-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService);
        }

        // SEC-07
        @Test
        void shouldRejectAssigneeUpdatingTask() throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        // Act & Assert
        mockMvc.perform(put("/api/tasks/1")
                .header("Authorization", "Bearer assignee-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createTaskRequestBody()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService);
        }

        // SEC-08
        @Test
        void shouldRejectAssigneeDeletingTask() throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        // Act & Assert
        mockMvc.perform(delete("/api/tasks/1")
                .header("Authorization", "Bearer assignee-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService);
        }

        // SEC-09
        @Test
        void shouldAllowAssigneeToUpdateTaskStatus() throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        when(taskService.updateTaskStatus(
                eq(1L),
                any(UpdateTaskStatusRequest.class),
                eq(ASSIGNEE)))
                .thenReturn(createTaskResponse(
                        TaskStatus.IN_PROGRESS));

        // Act & Assert
        mockMvc.perform(patch("/api/tasks/1/status")
                .header("Authorization", "Bearer assignee-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                                "status": "IN_PROGRESS"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"));

        verify(taskService).updateTaskStatus(
                eq(1L),
                eq(new UpdateTaskStatusRequest(
                        TaskStatus.IN_PROGRESS)),
                eq(ASSIGNEE));
        }

        // SEC-10
        @Test
        void shouldAllowAssignerToGetEligibleAssignees()
                throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        when(userService.getEligibleAssignees())
                .thenReturn(List.of(
                        new UserResponse(
                                "assignee-001",
                                "assignee1",
                                "Test Assignee"
                        )
                ));

        // Act & Assert
        mockMvc.perform(get("/api/users/assignees")
                .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id")
                        .value("assignee-001"))
                .andExpect(jsonPath("$[0].displayName")
                        .value("Test Assignee"));

        verify(userService).getEligibleAssignees();
        }

        // SEC-11
        @Test
        void shouldRejectAssigneeGettingEligibleAssignees()
                throws Exception {

        // Arrange
        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        // Act & Assert
        mockMvc.perform(get("/api/users/assignees")
                .header("Authorization", "Bearer assignee-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userService);
        }

        // SEC-12
        @Test
        void shouldRejectAccessToUndefinedEndpoint()
                throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        // Act & Assert
        mockMvc.perform(post("/api/tasks/bulk-delete")
                .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(taskService, userService);
        }

        // SEC-13
        @Test
        void shouldAllowAssignerToCreateTask() throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        when(taskService.createTask(
                any(CreateTaskRequest.class),
                eq(ASSIGNER)))
                .thenReturn(createTaskResponse(TaskStatus.TODO));

        // Act & Assert
        mockMvc.perform(post("/api/tasks")
                .header("Authorization", "Bearer assigner-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createTaskRequestBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.createdById")
                        .value("assigner-001"));

        verify(taskService).createTask(
                any(CreateTaskRequest.class),
                eq(ASSIGNER));
        }

        // SEC-14
        @Test
        void shouldAllowAssignerToUpdateTask() throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        when(taskService.updateTask(
                eq(1L),
                any(UpdateTaskRequest.class),
                eq(ASSIGNER)))
                .thenReturn(createTaskResponse(TaskStatus.TODO));

        // Act & Assert
        mockMvc.perform(put("/api/tasks/1")
                .header("Authorization", "Bearer assigner-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createTaskRequestBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(taskService).updateTask(
                eq(1L),
                any(UpdateTaskRequest.class),
                eq(ASSIGNER));
        }

        // SEC-15
        @Test
        void shouldAllowAssignerToDeleteTask() throws Exception {

        // Arrange
        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        // Act & Assert
        mockMvc.perform(delete("/api/tasks/1")
                .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(
                1L,
                ASSIGNER
        );
        }

        // SEARCH-SEC-01
        @Test
        void shouldRejectUnauthenticatedSearch() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("search", "website"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
        }

        // SEARCH-SEC-02
        @Test
        void shouldAllowAuthenticatedAssigneeToSearch() throws Exception {

        mockJwt(
                "assignee-token",
                "assignee-001",
                List.of("assignee")
        );

        when(taskService.getAllTasks(
                null, null, "website", ASSIGNEE))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer assignee-token")
                        .param("search", "website"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(taskService).getAllTasks(
                null, null, "website", ASSIGNEE);
        } 
        
        // HIST-SEC-01
        @Test
        void shouldRejectUnauthenticatedHistoryRequest() throws Exception {

        mockMvc.perform(get("/api/tasks/1/status-history"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(historyService);
        }

        // HIST-SEC-02
        @Test
        void shouldAllowAssignerToReadStatusHistory() throws Exception {

        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        when(historyService.getHistory(1L, ASSIGNER))
                .thenReturn(List.of(
                        new TaskStatusHistoryResponse(
                                1L,
                                1L,
                                TaskStatus.TODO,
                                TaskStatus.IN_PROGRESS,
                                "assigner-001",
                                "Test Assigner",
                                Instant.parse("2026-12-18T10:00:00Z")
                        )
                ));

        mockMvc.perform(get("/api/tasks/1/status-history")
                        .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].previousStatus").value("TODO"))
                .andExpect(jsonPath("$[0].newStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].changedByDisplayName")
                        .value("Test Assigner"));

        verify(historyService).getHistory(1L, ASSIGNER);
        }

        // HIST-SEC-03
        @Test
        void shouldAllowAssigneeToReadStatusHistory() throws Exception {

        mockJwt("assignee-token", "assignee-001",
                List.of("assignee"));

        when(historyService.getHistory(1L, ASSIGNEE))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/tasks/1/status-history")
                        .header("Authorization", "Bearer assignee-token"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(historyService).getHistory(1L, ASSIGNEE);
        }

        // HIST-SEC-04
        @Test
        void shouldRejectHistoryRequestWithoutApplicationRole()
                throws Exception {

        mockJwt("other-token", "other-user",
                List.of("offline_access"));

        mockMvc.perform(get("/api/tasks/1/status-history")
                        .header("Authorization", "Bearer other-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(historyService);
        }

        // HIST-SEC-05
        @Test
        void shouldRejectDirectCreationOfHistoryEntries()
                throws Exception {

        mockJwt("assigner-token", "assigner-001",
                List.of("assigner"));

        mockMvc.perform(post("/api/tasks/1/status-history")
                        .header("Authorization", "Bearer assigner-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(historyService);
        }
}