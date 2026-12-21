package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class TokenRevokingLogoutHandlerTest {

    @Mock
    private GymFacade facade;

    @InjectMocks
    private TokenRevokingLogoutHandler handler;

    @Test
    void validToken_isRevoked() {
        Instant expiresAt = Instant.parse("2026-11-26T11:00:00Z");
        Jwt jwt = Jwt.withTokenValue("good-token").header("alg", "HS256")
                .subject("Emily.Johnson").jti("token-id").issuedAt(expiresAt.minusSeconds(3600)).expiresAt(expiresAt)
                .build();

        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(), new JwtAuthenticationToken(jwt));

        verify(facade).revokeToken("Emily.Johnson", "token-id", expiresAt);
    }
}
