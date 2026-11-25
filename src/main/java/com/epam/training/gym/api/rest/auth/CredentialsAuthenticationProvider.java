package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.metrics.GymMetrics;
import com.epam.training.gym.model.auth.Credentials;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CredentialsAuthenticationProvider implements AuthenticationProvider {

    private final GymFacade facade;
    private final GymMetrics gymMetrics;

    public CredentialsAuthenticationProvider(GymFacade facade, GymMetrics gymMetrics) {
        this.facade = facade;
        this.gymMetrics = gymMetrics;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        Credentials credentials = new Credentials(authentication.getName(), String.valueOf(authentication.getCredentials()));
        // A user is either a trainee or a trainer, so one successful check is enough
        if (!facade.matchTraineeCredentials(credentials) && !facade.matchTrainerCredentials(credentials)) {
            gymMetrics.authenticationFailed();
            throw new BadCredentialsException("Invalid username or password");
        }
        return UsernamePasswordAuthenticationToken.authenticated(credentials.username(), null, List.of());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
