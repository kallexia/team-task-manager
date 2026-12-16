package com.northwind.teamtaskmanager.security;

import java.util.Set;

public record AuthenticatedUser(
        String userId,
        Set<String> roles
) {

    public AuthenticatedUser {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated user ID must not be empty"
            );
        }

        roles = Set.copyOf(roles);
    }

    public boolean isAssigner() {
        return roles.contains("ROLE_ASSIGNER");
    }

    public boolean isAssignee() {
        return roles.contains("ROLE_ASSIGNEE");
    }
}