package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Rejects a token of a deleted user, also when a new user got the same username. */
@Component
public class JwtUserValidator implements OAuth2TokenValidator<Jwt> {

    private final GymFacade facade;

    public JwtUserValidator(GymFacade facade) {
        this.facade = facade;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Object tokenUserId = jwt.getClaims().get(JwtService.USER_ID_CLAIM);
        boolean ownerExists = tokenUserId instanceof Number number
                && facade.findUserId(jwt.getSubject()).filter(id -> id == number.longValue()).isPresent();
        return ownerExists
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Token user does not exist", null));
    }
}
