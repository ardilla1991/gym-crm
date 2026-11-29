package com.epam.training.gym.api.rest.dto;

import com.epam.training.gym.model.auth.PasswordPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The username comes from the token, not from the body. */
public record ChangePasswordRequest(
        @NotBlank
        String oldPassword,

        @NotBlank
        @Size(min = PasswordPolicy.LENGTH, max = PasswordPolicy.LENGTH,
                message = "must contain exactly {min} characters")
        String newPassword) {
}
