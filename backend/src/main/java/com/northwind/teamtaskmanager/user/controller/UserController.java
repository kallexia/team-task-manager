package com.northwind.teamtaskmanager.user.controller;

import com.northwind.teamtaskmanager.user.dto.UserResponse;
import com.northwind.teamtaskmanager.user.service.UserService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/assignees")
    public List<UserResponse> getEligibleAssignees() {

        return userService.getEligibleAssignees();
    }
}