package com.northwind.teamtaskmanager.task.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class TaskStatusTest {

    @ParameterizedTest
    @CsvSource({
        "TODO, TODO, true",
        "TODO, IN_PROGRESS, true",
        "TODO, BLOCKED, false",
        "TODO, DONE, false",

        "IN_PROGRESS, TODO, false",
        "IN_PROGRESS, IN_PROGRESS, true",
        "IN_PROGRESS, BLOCKED, true",
        "IN_PROGRESS, DONE, true",

        "BLOCKED, TODO, false",
        "BLOCKED, IN_PROGRESS, true",
        "BLOCKED, BLOCKED, true",
        "BLOCKED, DONE, false",

        "DONE, TODO, false",
        "DONE, IN_PROGRESS, false",
        "DONE, BLOCKED, false",
        "DONE, DONE, true"
    })
    void shouldValidateStatusTransition(
            TaskStatus currentStatus,
            TaskStatus nextStatus,
            boolean expected) {

        boolean result = currentStatus.canTransitionTo(nextStatus);

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldRejectNullStatus() {

        for (TaskStatus status : TaskStatus.values()) {

            assertThat(status.canTransitionTo(null))
                    .isFalse();
        }
    }
}
