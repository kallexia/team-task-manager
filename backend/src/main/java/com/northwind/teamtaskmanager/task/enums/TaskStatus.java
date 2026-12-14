package com.northwind.teamtaskmanager.task.enums;

public enum TaskStatus {

    TODO,
    IN_PROGRESS,
    BLOCKED,
    DONE;

    public boolean canTransitionTo(TaskStatus nextStatus) {

        if (nextStatus == null) {
            return false;
        }

        if (this == nextStatus) {
            return true;
        }

        return switch (this) {
            case TODO -> nextStatus == IN_PROGRESS;

            case IN_PROGRESS -> nextStatus == DONE
                    || nextStatus == BLOCKED;

            case BLOCKED -> nextStatus == IN_PROGRESS;

            case DONE -> false;
        };
    }
}
