package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/**
 * Logout revokes the token of the request. It runs after the Bearer token is checked,
 * so the authentication always holds a valid token.
 */
@Component
public class TokenRevokingLogoutHandler implements LogoutHandler {

    private final GymFacade facade;

    public TokenRevokingLogoutHandler(GymFacade facade) {
        this.facade = facade;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        Jwt jwt = ((JwtAuthenticationToken) authentication).getToken();
        facade.revokeToken(jwt.getSubject(), jwt.getId(), jwt.getExpiresAt());
    }
}
