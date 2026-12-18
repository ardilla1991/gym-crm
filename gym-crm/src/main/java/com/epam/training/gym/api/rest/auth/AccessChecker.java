package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.rest.exception.AccessDeniedException;

import java.security.Principal;

public final class AccessChecker {

    private AccessChecker() {
    }

    /**
     * @param username the user whose data the request changes: from the path or the request body
     * @throws AccessDeniedException if it is not the signed-in user
     */
    public static void requireOwner(Principal principal, String username) {
        if (!principal.getName().equals(username)) {
            throw new AccessDeniedException("User " + principal.getName() + " can not change data of " + username);
        }
    }
}
