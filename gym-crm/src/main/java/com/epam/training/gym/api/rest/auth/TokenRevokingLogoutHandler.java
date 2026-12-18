package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/**
 * Logout revokes the token of the request. Spring runs Logout before the Bearer token is checked,
 * so the handler reads and checks the token itself; without a valid token there is nothing to sign out.
 */
@Component
public class TokenRevokingLogoutHandler implements LogoutHandler {

    private final BearerTokenResolver tokenResolver = new DefaultBearerTokenResolver();
    private final JwtDecoder jwtDecoder;
    private final GymFacade facade;

    public TokenRevokingLogoutHandler(JwtDecoder jwtDecoder, GymFacade facade) {
        this.jwtDecoder = jwtDecoder;
        this.facade = facade;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        try {
            String token = tokenResolver.resolve(request);
            if (token != null) {
                Jwt jwt = jwtDecoder.decode(token);
                facade.revokeToken(jwt.getSubject(), jwt.getId(), jwt.getExpiresAt());
            }
        } catch (OAuth2AuthenticationException | JwtException e) {
            // A malformed, expired or already revoked token: it can not be used anyway
        }
    }
}
