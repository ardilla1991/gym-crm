package com.epam.training.gym.service.impl;

import com.epam.training.gym.model.User;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.model.auth.LoginPolicy;
import com.epam.training.gym.model.auth.PasswordPolicy;
import com.epam.training.gym.persistence.dao.UserDao;
import com.epam.training.gym.service.UserService;
import com.epam.training.gym.service.auth.UserAuthenticator;
import com.epam.training.gym.service.exception.InvalidInputException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private UserAuthenticator userAuthenticator;
    private UserDao userDao;
    private Clock clock;

    @Autowired
    public void setUserAuthenticator(UserAuthenticator userAuthenticator) {
        this.userAuthenticator = userAuthenticator;
    }

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = userDao;
    }

    @Autowired
    public void setClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        userAuthenticator.authenticate(credentials);
        if (newPassword == null || newPassword.isBlank()) {
            throw new InvalidInputException("New password must not be blank");
        }
        if (newPassword.length() != PasswordPolicy.LENGTH) {
            throw new InvalidInputException(
                    "New password must contain exactly " + PasswordPolicy.LENGTH + " characters");
        }
        // The user exists: the credentials were just checked
        User user = userDao.findByUsername(credentials.username()).orElseThrow();
        userDao.updatePassword(user, newPassword);
        log.info("Password changed: username={}", credentials.username());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findId(String username) {
        return userDao.findByUsername(username).map(User::getId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlocked(String username) {
        return userDao.findByUsername(username)
                .map(User::getBlockedUntil)
                .filter(blockedUntil -> blockedUntil.isAfter(clock.instant()))
                .isPresent();
    }

    @Override
    @Transactional
    public void loginFailed(String username) {
        // The row lock makes parallel failed logins count one after another
        userDao.findByUsernameForUpdate(username).ifPresent(user -> {
            int failedLogins = user.getFailedLogins() + 1;
            if (failedLogins < LoginPolicy.MAX_FAILED_LOGINS) {
                user.setFailedLogins(failedLogins);
            } else {
                // After the block the user gets all attempts again
                user.setFailedLogins(0);
                user.setBlockedUntil(clock.instant().plus(LoginPolicy.BLOCK_DURATION));
                log.warn("User blocked after {} failed logins: username={}, until={}",
                        failedLogins, username, user.getBlockedUntil());
            }
            userDao.updateLoginAttempts(user);
        });
    }

    @Override
    @Transactional
    public void loginSucceeded(String username) {
        // Most logins come after no failures: then nothing is written
        userDao.findByUsername(username)
                .filter(user -> user.getFailedLogins() > 0 || user.getBlockedUntil() != null)
                .ifPresent(user -> {
                    user.setFailedLogins(0);
                    user.setBlockedUntil(null);
                    userDao.updateLoginAttempts(user);
                });
    }
}
