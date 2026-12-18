package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.metrics.GymMetrics;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.model.auth.LoginPolicy;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CredentialsAuthenticationProvider implements AuthenticationProvider {

    static final String BLOCKED_MESSAGE = "User is blocked for " + LoginPolicy.BLOCK_DURATION.toMinutes()
            + " minutes after " + LoginPolicy.MAX_FAILED_LOGINS + " failed logins";

    private final GymFacade facade;
    private final GymMetrics gymMetrics;

    public CredentialsAuthenticationProvider(GymFacade facade, GymMetrics gymMetrics) {
        this.facade = facade;
        this.gymMetrics = gymMetrics;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String username = authentication.getName();
        // A blocked user is refused before the password check: even the right password does not help
        if (facade.isUserBlocked(username)) {
            throw new LockedException(BLOCKED_MESSAGE);
        }
        Credentials credentials = new Credentials(username, String.valueOf(authentication.getCredentials()));
        // A user is either a trainee or a trainer, so one successful check is enough
        if (!facade.matchTraineeCredentials(credentials) && !facade.matchTrainerCredentials(credentials)) {
            facade.loginFailed(username);
            gymMetrics.authenticationFailed();
            throw new BadCredentialsException("Invalid username or password");
        }
        facade.loginSucceeded(username);
        return UsernamePasswordAuthenticationToken.authenticated(username, null, List.of());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
