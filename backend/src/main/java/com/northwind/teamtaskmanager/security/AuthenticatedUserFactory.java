package com.northwind.teamtaskmanager.security;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedUserFactory {

    private static final Set<String> APPLICATION_ROLES =
            Set.of("ROLE_ASSIGNER", "ROLE_ASSIGNEE");

    public AuthenticatedUser from(Authentication authentication) {

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {

            throw new AuthenticationCredentialsNotFoundException(
                    "Valid JWT authentication is required"
            );
        }

        String userId = jwtAuthentication.getToken().getSubject();

        if (userId == null || userId.isBlank()) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Authenticated user identifier is missing"
            );
        }

        Set<String> roles = jwtAuthentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(APPLICATION_ROLES::contains)
                .collect(Collectors.toUnmodifiableSet());

        if (roles.isEmpty()) {
            throw new AccessDeniedException(
                    "No supported application role found"
            );
        }

        return new AuthenticatedUser(userId, roles);
    }
}