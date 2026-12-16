package com.northwind.teamtaskmanager.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter =
            new KeycloakJwtAuthenticationConverter();


    private Jwt createJwt(List<String> roles) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("test-user-001")
                .claim("realm_access", Map.of("roles", roles))
                .build();
    }

    // JWT-01
    @Test
    void shouldConvertAssignerRole() {

        // Arrange
        Jwt jwt = createJwt(
                List.of("assigner", "offline_access")
        );

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication)
                .isInstanceOf(JwtAuthenticationToken.class);

        assertThat(authentication.getName())
                .isEqualTo("test-user-001");

        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ASSIGNER");
    }

    // JWT-02
    @Test
    void shouldConvertAssigneeRole() {

        // Arrange
        Jwt jwt = createJwt(List.of("assignee"));

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ASSIGNEE");
    }

    // JWT-03
    @Test
    void shouldConvertBothApplicationRoles() {

        // Arrange
        Jwt jwt = createJwt(
                List.of("assigner", "assignee")
        );

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder(
                        "ROLE_ASSIGNER",
                        "ROLE_ASSIGNEE"
                );
    }

    // JWT-04
    @Test
    void shouldIgnoreUnsupportedRoles() {

        // Arrange
        Jwt jwt = createJwt(
                List.of(
                        "offline_access",
                        "uma_authorization",
                        "admin"
                )
        );

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities())
                .isEmpty();
    }

    // JWT-05
    @Test
    void shouldReturnNoAuthoritiesWhenRealmAccessIsMissing() {

        // Arrange
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("test-user-001")
                .build();

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities())
                .isEmpty();
    }

    // JWT-06
    @Test
    void shouldReturnNoAuthoritiesWhenRolesAreMissing() {

        // Arrange
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("test-user-001")
                .claim("realm_access", Map.of())
                .build();

        // Act
        var authentication = converter.convert(jwt);

        // Assert
        assertThat(authentication.getAuthorities())
                .isEmpty();
    }
}