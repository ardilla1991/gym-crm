package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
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
import java.util.UUID;

@Component
public class JwtService {

    /** The id of the user: a username can be given again to a new user after the profile is deleted. */
    static final String USER_ID_CLAIM = "uid";

    private final JwtEncoder jwtEncoder;
    private final GymFacade facade;
    private final Duration lifetime;
    private final Clock clock;

    public JwtService(JwtEncoder jwtEncoder, GymFacade facade, @Value("${gym.jwt.lifetime}") Duration lifetime,
                      Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.facade = facade;
        this.lifetime = lifetime;
        this.clock = clock;
    }

    public String createToken(String username) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .subject(username)
                .claim(USER_ID_CLAIM, facade.findUserId(username).orElseThrow())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
