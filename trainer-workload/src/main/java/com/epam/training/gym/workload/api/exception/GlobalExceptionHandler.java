package com.epam.training.gym.workload.api.exception;

import com.epam.training.gym.workload.service.exception.InvalidInputException;
import com.epam.training.gym.workload.service.exception.WorkloadNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Objects;
import java.util.stream.Collectors;

/** Turns exceptions from the controllers into HTTP statuses with an ApiError body. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(WorkloadNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(WorkloadNotFoundException e) {
        return respond(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** @Valid failed: lists every invalid field, for example "username: must not be blank". */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return respond(HttpStatus.BAD_REQUEST, message);
    }

    /** The body is not valid JSON or has a wrong value, for example an unknown action type. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException e) {
        return respond(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
    }

    /** A path parameter has a wrong format, for example year=abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return respond(HttpStatus.BAD_REQUEST, "Invalid value '" + e.getValue() + "' of parameter '" + e.getName() + "'");
    }

    /** A service rule for the input failed, for example a month out of 1-12. */
    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<ApiError> handleInvalidInput(InvalidInputException e) {
        return respond(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Spring MVC errors (404, 405...) keep their status and headers; anything else is a 500 without details. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception e) {
        if (e instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            String detail = Objects.requireNonNullElse(springError.getBody().getDetail(), e.getMessage());
            // Spring's own headers are kept: for example Allow for 405, which HTTP requires
            return ResponseEntity.status(status).headers(springError.getHeaders())
                    .body(new ApiError(status.value(), status.getReasonPhrase(), detail));
        }
        // The client gets no details, so the log must have them all
        log.error("Unexpected error", e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
