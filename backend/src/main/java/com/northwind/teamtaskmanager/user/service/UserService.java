package com.northwind.teamtaskmanager.user.service;

import com.northwind.teamtaskmanager.user.client.KeycloakAdminClient;
import com.northwind.teamtaskmanager.user.dto.KeycloakUserRepresentation;
import com.northwind.teamtaskmanager.user.dto.UserResponse;
import com.northwind.teamtaskmanager.exception.InvalidAssigneeException;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.Map;
import java.util.Set;

@Service
public class UserService {

    private final KeycloakAdminClient keycloakAdminClient;

    public UserService(KeycloakAdminClient keycloakAdminClient) {
        this.keycloakAdminClient = keycloakAdminClient;
    }

    public List<UserResponse> getEligibleAssignees() {

        return keycloakAdminClient.getAssignees()
                .stream()
                .filter(KeycloakUserRepresentation::enabled)
                .map(this::toUserResponse)
                .sorted(Comparator.comparing(
                        UserResponse::displayName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();
    }

    public void validateAssignee(String assigneeId) {

        if (assigneeId == null || assigneeId.isBlank()) {
            throw new InvalidAssigneeException(assigneeId);
        }

        boolean eligible = keycloakAdminClient.getAssignees()
                .stream()
                .filter(KeycloakUserRepresentation::enabled)
                .anyMatch(user -> assigneeId.equals(user.id()));

        if (!eligible) {
            throw new InvalidAssigneeException(assigneeId);
        }
    }

    public Map<String, String> resolveDisplayNames(
            Set<String> userIds
    ) {
        if (userIds.isEmpty()) {
            return Map.of();
        }

        Map<String, String> displayNames = new HashMap<>();

        keycloakAdminClient.getAllUsers()
                .stream()
                .filter(user -> userIds.contains(user.id()))
                .forEach(user -> displayNames.put(
                        user.id(),
                        resolveDisplayName(user)
                ));

        return Map.copyOf(displayNames);
    }

    private UserResponse toUserResponse(
            KeycloakUserRepresentation user
    ) {

        return new UserResponse(
                user.id(),
                user.username(),
                resolveDisplayName(user)
        );
    }

    private String resolveDisplayName(
            KeycloakUserRepresentation user
    ) {

        String fullName = Stream.of(
                        user.firstName(),
                        user.lastName()
                )
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .collect(Collectors.joining(" "));

        return fullName.isBlank()
                ? user.username()
                : fullName;
    }
}