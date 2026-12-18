package com.northwind.teamtaskmanager.task.controller;

import com.northwind.teamtaskmanager.exception.GlobalExceptionHandler;
import com.northwind.teamtaskmanager.exception.TaskNotFoundException;
import com.northwind.teamtaskmanager.security.AuthenticatedUser;
import com.northwind.teamtaskmanager.security.AuthenticatedUserFactory;
import com.northwind.teamtaskmanager.security.KeycloakJwtAuthenticationConverter;
import com.northwind.teamtaskmanager.security.SecurityConfig;
import com.northwind.teamtaskmanager.task.dto.CreateTaskCommentRequest;
import com.northwind.teamtaskmanager.task.dto.TaskCommentResponse;
import com.northwind.teamtaskmanager.task.service.TaskCommentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskCommentController.class)
@Import({
        SecurityConfig.class,
        KeycloakJwtAuthenticationConverter.class,
        AuthenticatedUserFactory.class,
        GlobalExceptionHandler.class
})
class TaskCommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskCommentService commentService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String URL =
            "/api/tasks/1/comments";

    private static final String TOKEN = "test-token";

    private static final AuthenticatedUser ASSIGNEE =
            new AuthenticatedUser(
                    "assignee-001",
                    Set.of("ROLE_ASSIGNEE")
            );

    private static final AuthenticatedUser ASSIGNER =
            new AuthenticatedUser(
                    "assigner-001",
                    Set.of("ROLE_ASSIGNER")
            );

    private void mockJwt(String userId, String role) {

        Jwt jwt = Jwt.withTokenValue(TOKEN)
                .header("alg", "RS256")
                .subject(userId)
                .claim(
                        "realm_access",
                        Map.of("roles", List.of(role))
                )
                .build();

        when(jwtDecoder.decode(TOKEN))
                .thenReturn(jwt);
    }

    private TaskCommentResponse createResponse() {

        return new TaskCommentResponse(
                1L,
                1L,
                "Test comment",
                "assignee-001",
                "Test Assignee",
                Instant.parse("2026-12-18T10:00:00Z")
        );
    }

    // COMMENT-CT-01
    @Test
    void shouldReturnTaskCommentsForAssigner() throws Exception {

        mockJwt("assigner-001", "assigner");

        when(commentService.getComments(1L, ASSIGNER))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get(URL)
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content")
                        .value("Test comment"));

        verify(commentService).getComments(1L, ASSIGNER);
    }

    // COMMENT-CT-02
    @Test
    void shouldReturnTaskCommentsForAssignee() throws Exception {

        mockJwt("assignee-001", "assignee");

        when(commentService.getComments(1L, ASSIGNEE))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get(URL)
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].createdByDisplayName")
                        .value("Test Assignee"));

        verify(commentService).getComments(1L, ASSIGNEE);
    }

    // COMMENT-CT-03
    @Test
    void shouldCreateCommentAndReturn201() throws Exception {

        mockJwt("assignee-001", "assignee");

        when(commentService.createComment(
                1L,
                new CreateTaskCommentRequest("Test comment"),
                ASSIGNEE
        )).thenReturn(createResponse());

        mockMvc.perform(post(URL)
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content": "Test comment"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.content")
                        .value("Test comment"));
    }

    // COMMENT-CT-04
    @Test
    void shouldRejectBlankComment() throws Exception {

        mockJwt("assignee-001", "assignee");

        mockMvc.perform(post(URL)
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(commentService);
    }

    // COMMENT-CT-05
    @Test
    void shouldRejectOversizedComment() throws Exception {

        mockJwt("assignee-001", "assignee");

        String body = """
                {"content":"%s"}
                """.formatted("x".repeat(2001));

        mockMvc.perform(post(URL)
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(commentService);
    }

    // COMMENT-CT-06
    @Test
    void shouldRejectUnauthenticatedRequests() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Test"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }

    // COMMENT-CT-07
    @Test
    void shouldRejectUserWithoutApplicationRole() throws Exception {

        mockJwt("other-user", "other-role");

        mockMvc.perform(get(URL)
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(URL)
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Test"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(commentService);
    }

    // COMMENT-CT-08
    @Test
    void shouldReturn404ForInaccessibleTask() throws Exception {

        mockJwt("assignee-001", "assignee");

        when(commentService.getComments(1L, ASSIGNEE))
                .thenThrow(new TaskNotFoundException(1L));

        mockMvc.perform(get(URL)
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isNotFound());
    }

    // COMMENT-CT-09
    @Test
    void shouldRejectCommentEditingAndDeletion() throws Exception {

        mockJwt("assigner-001", "assigner");

        mockMvc.perform(put(URL + "/1")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Updated"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete(URL + "/1")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isForbidden());

        verifyNoInteractions(commentService);
    }
}