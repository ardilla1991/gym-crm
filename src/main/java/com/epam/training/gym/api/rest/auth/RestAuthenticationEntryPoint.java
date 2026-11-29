package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.rest.exception.UserBlockedException;
import com.epam.training.gym.service.exception.AuthenticationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Sends Spring Security's 401 and 429 through GlobalExceptionHandler, so they get the same ApiError body as other errors. */
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver exceptionResolver;
    /** WWW-Authenticate of a 401: tells the client how to sign in, Basic for Login and Bearer elsewhere. */
    private final String challenge;

    public RestAuthenticationEntryPoint(HandlerExceptionResolver exceptionResolver, String challenge) {
        this.exceptionResolver = exceptionResolver;
        this.challenge = challenge;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         org.springframework.security.core.AuthenticationException authException) {
        RuntimeException exception = switch (authException) {
            case LockedException locked -> new UserBlockedException(locked.getMessage());
            case BadCredentialsException badCredentials -> new AuthenticationException();
            case InvalidBearerTokenException invalidToken -> new AuthenticationException("Invalid or expired token");
            default -> new AuthenticationException("Authentication required");
        };
        if (exception instanceof AuthenticationException) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge);
        }
        exceptionResolver.resolveException(request, response, null, exception);
    }
}
