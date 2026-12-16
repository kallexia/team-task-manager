
package com.northwind.teamtaskmanager.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(TaskNotFoundException.class)
        public ProblemDetail handleTaskNotFound(
                TaskNotFoundException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage());

        problem.setTitle("Task Not Found");

        return problem;
        }

        @ExceptionHandler(InvalidTaskStatusTransitionException.class)
        public ProblemDetail handleInvalidStatusTransition(
                InvalidTaskStatusTransitionException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                ex.getMessage());

        problem.setTitle("Invalid Status Transition");

        return problem;
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ProblemDetail handleValidationException(
                MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "One or more fields are invalid.");

        problem.setTitle("Validation Failed");
        problem.setProperty("errors", errors);

        return problem;
        }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ProblemDetail handleTypeMismatch(
                MethodArgumentTypeMismatchException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: " + ex.getName());

        problem.setTitle("Invalid Request Parameter");

        return problem;
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ProblemDetail handleUnreadableMessage(
                HttpMessageNotReadableException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "The request body is malformed or contains invalid values.");

        problem.setTitle("Invalid Request Body");

        return problem;
        }

        @ExceptionHandler(KeycloakUnavailableException.class)
        public ProblemDetail handleKeycloakUnavailable(
                KeycloakUnavailableException exception
        ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "The identity provider is currently unavailable."
        );

        problem.setTitle("Identity Provider Unavailable");

        return problem;
        }

        @ExceptionHandler(InvalidAssigneeException.class)
        public ProblemDetail handleInvalidAssignee(
                InvalidAssigneeException exception
        ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "The selected user is not an eligible assignee."
        );

        problem.setTitle("Invalid Assignee");

        return problem;
        }
        
}
