package com.epam.training.gym.api.rest.controller.api;

import com.epam.training.gym.api.rest.ApiDocumentation;
import com.epam.training.gym.api.rest.dto.ChangePasswordRequest;
import com.epam.training.gym.api.rest.dto.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.security.Principal;

/** Swagger documentation of AuthController: kept apart so that the controller shows only routing and logic. */
@Tag(name = "Login", description = "Login and password change for a trainee or a trainer")
public interface AuthApiDocs {

    @Operation(summary = "Login (item 3)",
            description = "Checks that the username and password match a trainee or a trainer "
                    + "and returns a token for the other calls.")
    @SecurityRequirement(name = ApiDocumentation.BASIC_AUTH)
    @ApiResponse(responseCode = "200", description = "Username and password are correct")
    @ApiResponse(responseCode = "401", description = "Missing or wrong username or password")
    @ApiResponse(responseCode = "429", description = "The user is blocked after too many failed logins")
    LoginResponse login(Principal principal);

    @Operation(summary = "Change password (item 4)",
            description = "The old and the new password go in the body. "
                    + "The new password must contain exactly 10 characters.")
    @SecurityRequirement(name = ApiDocumentation.BEARER_AUTH)
    @ApiResponse(responseCode = "200", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "The new password is blank or is not exactly 10 characters long")
    @ApiResponse(responseCode = "401", description = "Missing or invalid token, or wrong old password")
    void changePassword(Principal principal, ChangePasswordRequest request);
}
