package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TokenRevokingLogoutHandlerTest {

    @Mock
    private JwtDecoder jwtDecoder;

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
        when(jwtDecoder.decode("good-token")).thenReturn(jwt);

        handler.logout(withAuthorization("Bearer good-token"), new MockHttpServletResponse(), null);

        verify(facade).revokeToken("Emily.Johnson", "token-id", expiresAt);
    }

    @Test
    void noToken_revokesNothing() {
        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(), null);

        verifyNoInteractions(jwtDecoder, facade);
    }

    @Test
    void invalidToken_revokesNothing() {
        when(jwtDecoder.decode("bad-token")).thenThrow(new BadJwtException("bad"));

        handler.logout(withAuthorization("Bearer bad-token"), new MockHttpServletResponse(), null);

        verify(facade, never()).revokeToken(any(), any(), any());
    }

    @Test
    void malformedHeader_revokesNothing() {
        handler.logout(withAuthorization("Bearer !!!"), new MockHttpServletResponse(), null);

        verifyNoInteractions(jwtDecoder, facade);
    }

    private static MockHttpServletRequest withAuthorization(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, value);
        return request;
    }
}
