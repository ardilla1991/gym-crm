package com.epam.training.gym.model.auth;

import java.time.Duration;

/** Brute force protection: after this many failed logins in a row the user is blocked for a while. */
public final class LoginPolicy {

    public static final int MAX_FAILED_LOGINS = 3;
    public static final Duration BLOCK_DURATION = Duration.ofMinutes(5);

    private LoginPolicy() {
    }
}
