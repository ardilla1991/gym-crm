package com.epam.training.gym.service.impl;

import com.epam.training.gym.model.User;
import com.epam.training.gym.model.UserProfile;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.persistence.dao.UserDao;
import com.epam.training.gym.service.AccountService;
import com.epam.training.gym.service.auth.UserAuthenticator;
import com.epam.training.gym.service.exception.EntityNotFoundException;
import com.epam.training.gym.service.exception.InvalidStateException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Account operations shared by trainee and trainer services (Template Method).
 * Subclasses say where to find a profile by username.
 */
public abstract class AbstractProfileService<M extends UserProfile> implements AccountService<M> {

    /** Named after the real class: TraineeServiceImpl or TrainerServiceImpl. */
    protected final Logger log = LoggerFactory.getLogger(getClass());

    private final String profileName;
    private UserAuthenticator userAuthenticator;
    private UserDao userDao;

    protected AbstractProfileService(String profileName) {
        this.profileName = profileName;
    }

    @Autowired
    public void setUserAuthenticator(UserAuthenticator userAuthenticator) {
        this.userAuthenticator = userAuthenticator;
    }

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = userDao;
    }

    /** Trainee or trainer with this username: the only lookup that differs. */
    protected abstract Optional<M> findByUsername(String username);

    /** Profile with its linked list loaded: trainee's trainers or trainer's trainees. */
    protected abstract Optional<M> findProfileByUsername(String username);

    @Override
    @Transactional(readOnly = true)
    public M getProfile(String username) {
        M profile = getProfileWithDetails(username);
        log.info("{} profile read: username={}", profileName, username);
        return profile;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean matchCredentials(Credentials credentials) {
        // Profile first: the slow BCrypt check runs only for a user of this kind
        boolean matches = findByUsername(credentials.username()).isPresent() && userAuthenticator.matches(credentials);
        log.debug("{} credentials check: username={}, matches={}", profileName, credentials.username(), matches);
        return matches;
    }

    @Override
    @Transactional
    public void changeActiveStatus(String username, boolean active) {
        User user = getRequiredProfile(username).getUser();
        if (user.isActive() == active) {
            throw new InvalidStateException(profileName + " is already " + statusName(active));
        }
        user.setActive(active);
        userDao.updateActive(user);
        log.info("{} {} is now {}", profileName, username, statusName(active));
    }

    @Override
    @Transactional(readOnly = true)
    public M getRequiredProfile(String username) {
        return findByUsername(username).orElseThrow(() -> new EntityNotFoundException(profileName, username));
    }

    /** The profile with its linked list loaded: for operations that return the whole profile. */
    protected M getProfileWithDetails(String username) {
        return findProfileByUsername(username).orElseThrow(() -> new EntityNotFoundException(profileName, username));
    }

    private static String statusName(boolean active) {
        return active ? "active" : "inactive";
    }
}
