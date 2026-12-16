package com.northwind.teamtaskmanager.user.client;

import com.northwind.teamtaskmanager.exception.KeycloakUnavailableException;
import com.northwind.teamtaskmanager.user.config.KeycloakProperties;
import com.northwind.teamtaskmanager.user.dto.KeycloakTokenResponse;
import com.northwind.teamtaskmanager.user.dto.KeycloakUserRepresentation;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class KeycloakAdminClient {

    private static final long TOKEN_EXPIRY_BUFFER_SECONDS = 30;
    private static final int PAGE_SIZE = 100;

    private final KeycloakProperties properties;
    private final RestClient restClient;

    private String accessToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public KeycloakAdminClient(KeycloakProperties properties) {
        this.properties = properties;

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(5000);

        this.restClient = RestClient.builder()
                .baseUrl(properties.getServerUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public List<KeycloakUserRepresentation> getAssignees() {

        return fetchUsers(
                "/admin/realms/{realm}/roles/assignee/users"
        );
    }

    public List<KeycloakUserRepresentation> getAllUsers() {

        return fetchUsers(
                "/admin/realms/{realm}/users"
        );
    }

    private List<KeycloakUserRepresentation> fetchUsers(
            String path
    ) {

        List<KeycloakUserRepresentation> users =
                new ArrayList<>();


        try {
            while (true) {

                List<KeycloakUserRepresentation> page =
                        restClient.get()
                                .uri(uriBuilder -> uriBuilder
                                        .path(path)
                                        .queryParam("first", firstOffset(users))
                                        .queryParam("max", PAGE_SIZE)
                                        .build(properties.getRealm()))
                                .headers(headers ->
                                        headers.setBearerAuth(getAccessToken()))
                                .retrieve()
                                .body(new ParameterizedTypeReference<
                                        List<KeycloakUserRepresentation>>() {});

                if (page == null) {
                    throw new KeycloakUnavailableException(
                            "Empty response from identity provider"
                    );
                }

                users.addAll(page);

                if (page.size() < PAGE_SIZE) {
                    break;
                }
            }

            return List.copyOf(users);

        } catch (RestClientException exception) {

            throw new KeycloakUnavailableException(
                    "Unable to retrieve users from identity provider",
                    exception
            );
        }
    }

    private int firstOffset(
            List<KeycloakUserRepresentation> users
    ) {
        return users.size();
    }

    private synchronized String getAccessToken() {

        if (accessToken != null
                && Instant.now()
                        .plusSeconds(TOKEN_EXPIRY_BUFFER_SECONDS)
                        .isBefore(tokenExpiresAt)) {

            return accessToken;
        }

        return requestAccessToken();
    }

    private String requestAccessToken() {

        if (properties.getClientSecret() == null
                || properties.getClientSecret().isBlank()) {

            throw new KeycloakUnavailableException(
                    "Identity provider client secret is not configured"
            );
        }

        MultiValueMap<String, String> form =
                new LinkedMultiValueMap<>();

        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.getClientId());
        form.add("client_secret", properties.getClientSecret());

        Instant requestedAt = Instant.now();

        try {

            KeycloakTokenResponse response =
                    restClient.post()
                            .uri(
                                    "/realms/{realm}/protocol/openid-connect/token",
                                    properties.getRealm()
                            )
                            .contentType(
                                    MediaType.APPLICATION_FORM_URLENCODED
                            )
                            .body(form)
                            .retrieve()
                            .body(KeycloakTokenResponse.class);

            if (response == null
                    || response.accessToken() == null
                    || response.accessToken().isBlank()
                    || response.expiresIn() <= 0) {

                throw new KeycloakUnavailableException(
                        "Invalid token response from identity provider"
                );
            }

            accessToken = response.accessToken();

            tokenExpiresAt = requestedAt
                    .plusSeconds(response.expiresIn());

            return accessToken;

        } catch (RestClientException exception) {

            throw new KeycloakUnavailableException(
                    "Unable to authenticate with identity provider",
                    exception
            );
        }
    }
}