package com.northwind.teamtaskmanager.user.service;

import com.northwind.teamtaskmanager.exception.InvalidAssigneeException;
import com.northwind.teamtaskmanager.exception.KeycloakUnavailableException;
import com.northwind.teamtaskmanager.user.client.KeycloakAdminClient;
import com.northwind.teamtaskmanager.user.dto.KeycloakUserRepresentation;
import com.northwind.teamtaskmanager.user.dto.UserResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private KeycloakAdminClient keycloakAdminClient;
    @InjectMocks
    private UserService userService;

    private static final KeycloakUserRepresentation ALICE =
            new KeycloakUserRepresentation("a", "alice", " Alice ", " Adams ", true);
    private static final KeycloakUserRepresentation BOB =
            new KeycloakUserRepresentation("b", "bob", null, " ", true);
    private static final KeycloakUserRepresentation DISABLED =
            new KeycloakUserRepresentation("d", "disabled", "Disabled", "User", false);

    // US-01
    @Test
    void shouldReturnEnabledAssigneesSortedByDisplayName() {
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(BOB, DISABLED, ALICE));
        assertThat(userService.getEligibleAssignees()).containsExactly(
                new UserResponse("a", "alice", "Alice Adams"),
                new UserResponse("b", "bob", "bob"));
        verify(keycloakAdminClient).getAssignees();
    }

    // US-02
    @Test
    void shouldReturnEmptyListWhenNoEligibleAssigneesExist() {
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(DISABLED));
        assertThat(userService.getEligibleAssignees()).isEmpty();
    }

    // US-03
    @Test
    void shouldAcceptEnabledAssignee() {
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(ALICE));
        assertThatCode(() -> userService.validateAssignee("a")).doesNotThrowAnyException();
        verify(keycloakAdminClient).getAssignees();
    }

    // US-04
    @Test
    void shouldRejectUnknownUser() {
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(ALICE));
        assertThatThrownBy(() -> userService.validateAssignee("unknown"))
                .isInstanceOf(InvalidAssigneeException.class);
    }

    // US-05
    @Test
    void shouldRejectUserWithoutAssigneeRole() {
        // Role-specific endpoint excludes assigner-only users.
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(ALICE));
        assertThatThrownBy(() -> userService.validateAssignee("assigner-only"))
                .isInstanceOf(InvalidAssigneeException.class);
        verify(keycloakAdminClient).getAssignees();
    }

    // US-06
    @Test
    void shouldRejectDisabledAssignee() {
        when(keycloakAdminClient.getAssignees()).thenReturn(List.of(DISABLED));
        assertThatThrownBy(() -> userService.validateAssignee("d"))
                .isInstanceOf(InvalidAssigneeException.class);
    }

    // US-07
    @Test
    void shouldRejectNullAndBlankIdsWithoutCallingKeycloak() {
        assertThatThrownBy(() -> userService.validateAssignee(null))
                .isInstanceOf(InvalidAssigneeException.class);
        assertThatThrownBy(() -> userService.validateAssignee("  "))
                .isInstanceOf(InvalidAssigneeException.class);
        verifyNoInteractions(keycloakAdminClient);
    }

    // US-08
    @Test
    void shouldResolveRequestedDisplayNamesIncludingDisabledUsers() {
        when(keycloakAdminClient.getAllUsers()).thenReturn(List.of(ALICE, BOB, DISABLED));
        assertThat(userService.resolveDisplayNames(Set.of("a", "b", "d", "missing")))
                .isEqualTo(Map.of("a", "Alice Adams", "b", "bob", "d", "Disabled User"));
        verify(keycloakAdminClient).getAllUsers();
        verifyNoMoreInteractions(keycloakAdminClient);
    }

    // US-09
    @Test
    void shouldReturnEmptyMapWithoutCallingKeycloak() {
        assertThat(userService.resolveDisplayNames(Set.of())).isEmpty();
        verifyNoInteractions(keycloakAdminClient);
    }

    // US-10
    @Test
    void shouldPropagateProviderFailureDuringAssigneeLookup() {
        when(keycloakAdminClient.getAssignees()).thenThrow(new KeycloakUnavailableException("Unavailable"));
        assertThatThrownBy(() -> userService.getEligibleAssignees())
                .isInstanceOf(KeycloakUnavailableException.class);
    }

    // US-11
    @Test
    void shouldPropagateProviderFailureDuringValidation() {
        when(keycloakAdminClient.getAssignees()).thenThrow(new KeycloakUnavailableException("Unavailable"));
        assertThatThrownBy(() -> userService.validateAssignee("a"))
                .isInstanceOf(KeycloakUnavailableException.class);
    }

    // US-12
    @Test
    void shouldPropagateProviderFailureDuringDisplayNameResolution() {
        when(keycloakAdminClient.getAllUsers()).thenThrow(new KeycloakUnavailableException("Unavailable"));
        assertThatThrownBy(() -> userService.resolveDisplayNames(Set.of("a")))
                .isInstanceOf(KeycloakUnavailableException.class);
    }
}
