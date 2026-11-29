package com.epam.training.gym.service;

import com.epam.training.gym.model.UserProfile;
import com.epam.training.gym.model.auth.Credentials;

/**
 * Account operations shared by trainees and trainers.
 * T is Trainee or Trainer.
 * The username of an operation is the signed-in user: the password is checked before the service is called.
 */
public interface AccountService<T extends UserProfile>  {

    /** True if a user with this username exists and the password matches. */
    boolean matchCredentials(Credentials credentials);

    /** @throws com.epam.training.gym.service.exception.EntityNotFoundException if the user has no profile of this kind */
    T getRequiredProfile(String username);

    /**
     * Any signed-in user, trainee or trainer, may read a profile by username.
     * @throws com.epam.training.gym.service.exception.EntityNotFoundException if there is no such profile
     */
    T getProfile(String username);

    /**
     * Activates or deactivates the user.
     * Not idempotent: setting the status the user already has is an error.
     * @throws com.epam.training.gym.service.exception.EntityNotFoundException if the user has no profile of this kind
     * @throws com.epam.training.gym.service.exception.InvalidStateException if the user already has this status
     */
    void changeActiveStatus(String username, boolean active);
}
