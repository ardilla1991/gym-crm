package com.epam.training.gym.api.rest.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The token from JwtService goes through the same decoder as a real call, built by JwtConfig. */
public class JwtServiceTest {

    private static final JwtConfig CONFIG = new JwtConfig();
    private static final SecretKey KEY = CONFIG.jwtSecretKey("test-secret-of-at-least-thirty-two-characters");
    private static final JwtDecoder DECODER = CONFIG.jwtDecoder(KEY);

    @Test
    void createToken_decodesToTheUsernameAndTheLifetime() {
        Instant now = Instant.now();
        JwtService jwtService = new JwtService(CONFIG.jwtEncoder(KEY), Duration.ofHours(1), Clock.fixed(now, ZoneOffset.UTC));

        Jwt jwt = DECODER.decode(jwtService.createToken("Emily.Johnson"));

        assertEquals("Emily.Johnson", jwt.getSubject());
        assertEquals(Duration.ofHours(1), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
    }

    @Test
    void expiredToken_isRejected() {
        Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));
        JwtService jwtService =
                new JwtService(CONFIG.jwtEncoder(KEY), Duration.ofHours(1), Clock.fixed(twoHoursAgo, ZoneOffset.UTC));
        String expired = jwtService.createToken("Emily.Johnson");

        assertThrows(JwtException.class, () -> DECODER.decode(expired));
    }

    @Test
    void tokenSignedWithAnotherKey_isRejected() {
        SecretKey otherKey = CONFIG.jwtSecretKey("another-secret-of-at-least-thirty-two-characters");
        String foreign = new JwtService(CONFIG.jwtEncoder(otherKey), Duration.ofHours(1), Clock.systemUTC())
                .createToken("Emily.Johnson");

        assertThrows(JwtException.class, () -> DECODER.decode(foreign));
    }
}
