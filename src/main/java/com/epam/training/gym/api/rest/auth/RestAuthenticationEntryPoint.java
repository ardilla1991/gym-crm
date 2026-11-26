package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.rest.exception.UserBlockedException;
import com.epam.training.gym.service.exception.AuthenticationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Through GlobalExceptionHandler: a 401 or 429 gets the same ApiError body as every other error. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver exceptionResolver;

    public RestAuthenticationEntryPoint(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         org.springframework.security.core.AuthenticationException authException) {
        RuntimeException exception;
        if (authException instanceof LockedException) {
            exception = new UserBlockedException(authException.getMessage());
        } else if (authException instanceof BadCredentialsException) {
            exception = new AuthenticationException();
        } else {
            exception = new AuthenticationException("Authentication required");
        }
        exceptionResolver.resolveException(request, response, null, exception);
    }
}
