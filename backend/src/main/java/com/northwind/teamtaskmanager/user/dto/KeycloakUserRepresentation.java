package com.northwind.teamtaskmanager.user.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakUserRepresentation(

        String id,
        String username,
        String firstName,
        String lastName,
        boolean enabled

) {}