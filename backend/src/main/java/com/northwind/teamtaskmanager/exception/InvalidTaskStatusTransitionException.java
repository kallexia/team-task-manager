package com.northwind.teamtaskmanager.exception;

import com.northwind.teamtaskmanager.task.enums.TaskStatus;

public class InvalidTaskStatusTransitionException extends RuntimeException {

    public InvalidTaskStatusTransitionException(
            TaskStatus currentStatus,
            TaskStatus nextStatus) {

        super("Invalid task status transition from "
                + currentStatus + " to " + nextStatus);
    }
}
