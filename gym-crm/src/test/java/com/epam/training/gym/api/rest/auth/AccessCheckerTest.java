package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.rest.exception.AccessDeniedException;
import org.junit.jupiter.api.Test;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AccessCheckerTest {

    private static final Principal EMILY = () -> "Emily.Johnson";

    @Test
    void requireOwner_sameUser_passes() {
        assertDoesNotThrow(() -> AccessChecker.requireOwner(EMILY, "Emily.Johnson"));
    }

    @Test
    void requireOwner_anotherUser_throws() {
        assertThrows(AccessDeniedException.class, () -> AccessChecker.requireOwner(EMILY, "John.Smith"));
    }
}
