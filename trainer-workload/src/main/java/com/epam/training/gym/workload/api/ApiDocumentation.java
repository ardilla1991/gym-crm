package com.epam.training.gym.workload.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI (Swagger) description of the API: its title and the Bearer sign-in.
 * It is a Spring bean on purpose: springdoc reads these annotations only from beans.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Trainer Workload API",
        version = "v1",
        description = "Monthly training minutes of the trainers. Errors are returned as ApiError: status, error, message."))
@SecurityScheme(
        name = ApiDocumentation.BEARER_AUTH,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "The token of a Gym CRM user, from its Login")
public class ApiDocumentation {

    public static final String BEARER_AUTH = "bearerAuth";
}
