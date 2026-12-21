package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Rejects a token after Logout, although its signature and expiry are still fine. */
@Component
public class NotRevokedTokenValidator implements OAuth2TokenValidator<Jwt> {

    private final GymFacade facade;

    public NotRevokedTokenValidator(GymFacade facade) {
        this.facade = facade;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        return facade.isTokenRevoked(jwt.getId())
                ? OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Token is revoked", null))
                : OAuth2TokenValidatorResult.success();
    }
}
