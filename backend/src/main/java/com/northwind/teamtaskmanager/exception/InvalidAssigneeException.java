package com.northwind.teamtaskmanager.exception;

public class InvalidAssigneeException extends RuntimeException {

    public InvalidAssigneeException(String assigneeId) {
        super("Invalid or ineligible assignee: " + assigneeId);
    }
}