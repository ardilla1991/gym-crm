package com.epam.training.gym.model.auth;

/**
 * Username and password for authentication.
 * toString() hides the password.
 */
public record Credentials(String username, String password) {

    @Override
    public String toString() {
        return "Credentials[username=" + username + "]";
    }
}
