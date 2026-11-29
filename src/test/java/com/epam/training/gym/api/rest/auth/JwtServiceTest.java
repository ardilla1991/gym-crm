package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** The token from JwtService goes through the same decoder as a real call, built by JwtConfig. */
@ExtendWith(MockitoExtension.class)
public class JwtServiceTest {

    private static final JwtConfig CONFIG = new JwtConfig();
    private static final SecretKey KEY = CONFIG.jwtSecretKey("test-secret-of-at-least-thirty-two-characters");
    private static final String USERNAME = "Emily.Johnson";
    private static final long USER_ID = 5L;

    @Mock
    private GymFacade facade;

    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        decoder = CONFIG.jwtDecoder(KEY, new NotRevokedTokenValidator(facade), new JwtUserValidator(facade));
        when(facade.findUserId(USERNAME)).thenReturn(Optional.of(USER_ID));
    }

    @Test
    void createToken_decodesToTheUserAndTheLifetime() {
        Instant now = Instant.now();

        Jwt jwt = decoder.decode(jwtService(KEY, Clock.fixed(now, ZoneOffset.UTC)).createToken(USERNAME));

        assertEquals(USERNAME, jwt.getSubject());
        assertEquals(USER_ID, ((Number) jwt.getClaims().get(JwtService.USER_ID_CLAIM)).longValue());
        assertEquals(Duration.ofHours(1), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
    }

    @Test
    void createToken_givesEveryTokenItsOwnId() {
        JwtService jwtService = jwtService(KEY, Clock.systemUTC());

        String first = decoder.decode(jwtService.createToken(USERNAME)).getId();
        String second = decoder.decode(jwtService.createToken(USERNAME)).getId();

        assertNotNull(first);
        assertNotEquals(first, second);
    }

    @Test
    void expiredToken_isRejected() {
        Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));
        String expired = jwtService(KEY, Clock.fixed(twoHoursAgo, ZoneOffset.UTC)).createToken(USERNAME);

        assertThrows(JwtException.class, () -> decoder.decode(expired));
    }

    @Test
    void tokenExpiredSecondsAgo_isRejected() {
        Instant issuedAt = Instant.now().minus(Duration.ofHours(1)).minusSeconds(5);
        String expired = jwtService(KEY, Clock.fixed(issuedAt, ZoneOffset.UTC)).createToken(USERNAME);

        assertThrows(JwtException.class, () -> decoder.decode(expired));
    }

    @Test
    void tokenSignedWithAnotherKey_isRejected() {
        SecretKey otherKey = CONFIG.jwtSecretKey("another-secret-of-at-least-thirty-two-characters");
        String foreign = jwtService(otherKey, Clock.systemUTC()).createToken(USERNAME);

        assertThrows(JwtException.class, () -> decoder.decode(foreign));
    }

    @Test
    void revokedToken_isRejected() {
        String token = jwtService(KEY, Clock.systemUTC()).createToken(USERNAME);
        String tokenId = decoder.decode(token).getId();
        when(facade.isTokenRevoked(tokenId)).thenReturn(true);

        JwtException e = assertThrows(JwtException.class, () -> decoder.decode(token));

        assertTrue(e.getMessage().contains("Token is revoked"), e.getMessage());
    }

    @Test
    void tokenOfDeletedUser_isRejected() {
        String token = jwtService(KEY, Clock.systemUTC()).createToken(USERNAME);
        when(facade.findUserId(USERNAME)).thenReturn(Optional.empty());

        JwtException e = assertThrows(JwtException.class, () -> decoder.decode(token));

        assertTrue(e.getMessage().contains("Token user does not exist"), e.getMessage());
    }

    @Test
    void tokenOfDeletedUser_isRejectedForNewUserWithSameUsername() {
        String token = jwtService(KEY, Clock.systemUTC()).createToken(USERNAME);
        when(facade.findUserId(USERNAME)).thenReturn(Optional.of(USER_ID + 1));

        JwtException e = assertThrows(JwtException.class, () -> decoder.decode(token));

        assertTrue(e.getMessage().contains("Token user does not exist"), e.getMessage());
    }

    private JwtService jwtService(SecretKey key, Clock clock) {
        return new JwtService(CONFIG.jwtEncoder(key), facade, Duration.ofHours(1), clock);
    }
}
