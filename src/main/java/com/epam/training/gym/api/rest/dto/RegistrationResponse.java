package com.epam.training.gym.api.rest.dto;

/**
 * The generated credentials for trainee/trainer registration and a token, so the new user can call the API at once.
 * The only response that contains a password: the user needs it to sign in.
 */
public record RegistrationResponse(String username, String password, String token) {
}
