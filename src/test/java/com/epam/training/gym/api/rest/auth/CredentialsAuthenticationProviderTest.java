package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.metrics.GymMetrics;
import com.epam.training.gym.model.auth.Credentials;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CredentialsAuthenticationProviderTest {

    private static final Credentials EMILY = new Credentials("Emily.Johnson", "secret");

    @Mock
    private GymFacade facade;

    @Mock
    private GymMetrics gymMetrics;

    @InjectMocks
    private CredentialsAuthenticationProvider provider;

    @Test
    void trainee_isAuthenticated() {
        when(facade.matchTraineeCredentials(EMILY)).thenReturn(true);

        Authentication result = provider.authenticate(signIn("Emily.Johnson", "secret"));

        assertTrue(result.isAuthenticated());
        assertEquals("Emily.Johnson", result.getName());
        assertNull(result.getCredentials());
        verify(facade).loginSucceeded("Emily.Johnson");
        verify(facade, never()).loginFailed(any());
        verify(gymMetrics, never()).authenticationFailed();
    }

    @Test
    void trainer_isAuthenticated() {
        when(facade.matchTraineeCredentials(EMILY)).thenReturn(false);
        when(facade.matchTrainerCredentials(EMILY)).thenReturn(true);

        assertTrue(provider.authenticate(signIn("Emily.Johnson", "secret")).isAuthenticated());
    }

    @Test
    void wrongPassword_throwsAndCountsFailure() {
        when(facade.matchTraineeCredentials(EMILY)).thenReturn(false);
        when(facade.matchTrainerCredentials(EMILY)).thenReturn(false);

        BadCredentialsException e = assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(signIn("Emily.Johnson", "secret")));

        assertEquals("Invalid username or password", e.getMessage());
        verify(facade).loginFailed("Emily.Johnson");
        verify(facade, never()).loginSucceeded(any());
        verify(gymMetrics).authenticationFailed();
    }

    @Test
    void blockedUser_isRefusedWithoutPasswordCheck() {
        when(facade.isUserBlocked("Emily.Johnson")).thenReturn(true);

        LockedException e = assertThrows(LockedException.class,
                () -> provider.authenticate(signIn("Emily.Johnson", "secret")));

        assertEquals("User is blocked for 5 minutes after 3 failed logins", e.getMessage());
        verify(facade, never()).matchTraineeCredentials(any());
        verify(facade, never()).loginFailed(any());
        verify(gymMetrics, never()).authenticationFailed();
    }

    @Test
    void supports_onlyUsernameAndPassword() {
        assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
        assertFalse(provider.supports(AnonymousAuthenticationToken.class));
    }

    private static Authentication signIn(String username, String password) {
        return UsernamePasswordAuthenticationToken.unauthenticated(username, password);
    }
}
