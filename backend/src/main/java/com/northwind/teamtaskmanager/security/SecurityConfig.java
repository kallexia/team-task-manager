package com.northwind.teamtaskmanager.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.http.HttpMethod;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final KeycloakJwtAuthenticationConverter jwtConverter;

    @Value("${app.cors.allowed-origin:http://localhost:4200}")
    private String allowedOrigin;

    public SecurityConfig(
            KeycloakJwtAuthenticationConverter jwtConverter) {
        this.jwtConverter = jwtConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)

            .cors(cors -> cors
                .configurationSource(corsConfigurationSource()))

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))

            .httpBasic(AbstractHttpConfigurer::disable)

            .formLogin(AbstractHttpConfigurer::disable)

            .authorizeHttpRequests(auth -> auth
                // OpenAPI documentation and Swagger UI
                .requestMatchers(
                    HttpMethod.GET,
                    "/v3/api-docs",
                    "/v3/api-docs/**",
                    "/v3/api-docs.yaml",
                    "/swagger-ui.html",
                    "/swagger-ui/**"
                ).permitAll()
                
                // Task retrieval: assigners and assignees
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tasks",
                    "/api/tasks/{id}"
                ).hasAnyRole("ASSIGNER", "ASSIGNEE")

                // Task creation: assigners only
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/tasks"
                ).hasRole("ASSIGNER")

                // Task editing: assigners only
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/tasks/{id}"
                ).hasRole("ASSIGNER")

                // Task deletion: assigners only
                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/tasks/{id}"
                ).hasRole("ASSIGNER")

                // Status updates: assigners and assignees
                .requestMatchers(
                    HttpMethod.PATCH,
                    "/api/tasks/{id}/status"
                ).hasAnyRole("ASSIGNER", "ASSIGNEE")

                // Task comment retrieval
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tasks/{taskId}/comments"
                ).hasAnyRole("ASSIGNER", "ASSIGNEE")

                // Task comment creation
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/tasks/{taskId}/comments"
                ).hasAnyRole("ASSIGNER", "ASSIGNEE")

                // Task status history retrieval
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tasks/{taskId}/status-history"
                ).hasAnyRole("ASSIGNER", "ASSIGNEE")
                
                // Eligible assignee lookup
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users/assignees"
                ).hasRole("ASSIGNER")

                // Deny all other requests
                .anyRequest().denyAll()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(jwtConverter)));

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of(allowedOrigin));

        configuration.setAllowedMethods(
                List.of(
                    "GET",
                    "POST",
                    "PUT",
                    "PATCH",
                    "DELETE",
                    "OPTIONS"
                ));

        configuration.setAllowedHeaders(
                List.of("Authorization", "Content-Type"));

        configuration.setExposedHeaders(
                List.of("Location"));

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/**", configuration);

        return source;
    }
}