package com.epam.training.gym.api.rest.dto;

/** The token for the next calls: Authorization: Bearer token. */
public record LoginResponse(String token) {
}
