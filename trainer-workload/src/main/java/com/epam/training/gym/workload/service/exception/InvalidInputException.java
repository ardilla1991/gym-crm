package com.epam.training.gym.workload.service.exception;

/** The input breaks a service rule that the request format can not express, for example a month out of 1-12. */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
