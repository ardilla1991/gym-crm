package com.epam.training.gym.service.impl;

import com.epam.training.gym.model.User;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.model.auth.LoginPolicy;
import com.epam.training.gym.persistence.dao.UserDao;
import com.epam.training.gym.service.auth.UserAuthenticator;
import com.epam.training.gym.service.exception.AuthenticationException;
import com.epam.training.gym.service.exception.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    private static final String USERNAME = "John.Smith";
    private static final String CURRENT_PASSWORD = "abcdef1234";
    private static final String NEW_PASSWORD = "newPass123";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, CURRENT_PASSWORD);
    private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

    @Mock
    private UserAuthenticator userAuthenticator;

    @Mock
    private UserDao userDao;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void stopTheClock() {
        userService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void changePassword_rightCredentials_savesNewPassword() {
        User user = User.builder().id(1L).username(USERNAME).build();
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        userService.changePassword(CREDENTIALS, NEW_PASSWORD);

        verify(userAuthenticator).authenticate(CREDENTIALS);
        verify(userDao).updatePassword(user, NEW_PASSWORD);
    }

    @Test
    void changePassword_wrongCredentials_throws() {
        doThrow(new AuthenticationException()).when(userAuthenticator).authenticate(CREDENTIALS);

        assertThrows(AuthenticationException.class, () -> userService.changePassword(CREDENTIALS, NEW_PASSWORD));

        verify(userDao, never()).updatePassword(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "          ", "336", "123456789", "12345678901"})
    void changePassword_invalidNewPassword_throwsAndKeepsOldPassword(String newPassword) {
        assertThrows(InvalidInputException.class, () -> userService.changePassword(CREDENTIALS, newPassword));

        verify(userDao, never()).updatePassword(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "336", "12345678901"})
    void changePassword_wrongPassword_isRejectedBeforeCheckingNewPassword(String newPassword) {
        doThrow(new AuthenticationException()).when(userAuthenticator).authenticate(CREDENTIALS);

        assertThrows(AuthenticationException.class, () -> userService.changePassword(CREDENTIALS, newPassword));
    }

    // ---------- brute force protection ----------

    @Test
    void isBlocked_blockNotOver_true() {
        stubUser(0, NOW.plusSeconds(1));

        assertTrue(userService.isBlocked(USERNAME));
    }

    @Test
    void isBlocked_blockOver_false() {
        stubUser(0, NOW);

        assertFalse(userService.isBlocked(USERNAME));
    }

    @Test
    void isBlocked_neverBlocked_false() {
        stubUser(0, null);

        assertFalse(userService.isBlocked(USERNAME));
    }

    @Test
    void isBlocked_unknownUser_false() {
        assertFalse(userService.isBlocked("No.Body"));
    }

    @Test
    void loginFailed_beforeTheLimit_countsWithoutBlocking() {
        User user = stubUser(LoginPolicy.MAX_FAILED_LOGINS - 2, null);

        userService.loginFailed(USERNAME);

        assertEquals(LoginPolicy.MAX_FAILED_LOGINS - 1, user.getFailedLogins());
        assertNull(user.getBlockedUntil());
        verify(userDao).updateLoginAttempts(user);
    }

    @Test
    void loginFailed_lastAllowedFailure_blocksAndStartsTheCountAgain() {
        User user = stubUser(LoginPolicy.MAX_FAILED_LOGINS - 1, null);

        userService.loginFailed(USERNAME);

        assertEquals(NOW.plus(LoginPolicy.BLOCK_DURATION), user.getBlockedUntil());
        assertEquals(0, user.getFailedLogins());
        verify(userDao).updateLoginAttempts(user);
    }

    @Test
    void loginFailed_unknownUser_changesNothing() {
        userService.loginFailed("No.Body");

        verify(userDao, never()).updateLoginAttempts(any());
    }

    @Test
    void loginSucceeded_afterFailuresAndBlock_clearsThem() {
        User user = stubUser(1, NOW.minusSeconds(1));

        userService.loginSucceeded(USERNAME);

        assertEquals(0, user.getFailedLogins());
        assertNull(user.getBlockedUntil());
        verify(userDao).updateLoginAttempts(user);
    }

    @Test
    void loginSucceeded_nothingToClear_doesNotWrite() {
        stubUser(0, null);

        userService.loginSucceeded(USERNAME);

        verify(userDao, never()).updateLoginAttempts(any());
    }

    private User stubUser(int failedLogins, Instant blockedUntil) {
        User user = User.builder().id(1L).username(USERNAME).failedLogins(failedLogins).blockedUntil(blockedUntil).build();
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        return user;
    }

}
