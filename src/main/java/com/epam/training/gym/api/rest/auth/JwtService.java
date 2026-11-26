package com.epam.training.gym.api.rest.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Component
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final Duration lifetime;
    private final Clock clock;

    public JwtService(JwtEncoder jwtEncoder, @Value("${gym.jwt.lifetime}") Duration lifetime, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.lifetime = lifetime;
        this.clock = clock;
    }

    /** A signed token for the next calls; the username is its subject, so Principal.getName() returns it. */
    public String createToken(String username) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
