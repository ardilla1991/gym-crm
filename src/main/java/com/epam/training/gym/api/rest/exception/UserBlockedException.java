package com.epam.training.gym.api.rest.exception;

/** The user is blocked for a while after too many failed logins. */
public class UserBlockedException extends RuntimeException {

    public UserBlockedException(String message) {
        super(message);
    }
}
