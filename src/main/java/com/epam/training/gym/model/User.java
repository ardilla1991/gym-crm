package com.epam.training.gym.model;

import com.epam.training.gym.model.validation.PersonName;
import lombok.*;

import java.time.Instant;

/** Common data of a trainee or a trainer: name, username, password and status. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class User {

    private Long id;

    @PersonName
    private String firstName;

    @PersonName
    private String lastName;

    /** Unique among all users, so a trainee and a trainer can never share a username. */
    private String username;

    /** Excluded from toString() so it never ends up in logs. */
    @ToString.Exclude
    private String password;

    private boolean isActive;

    /** Failed logins in a row; a successful login or a block starts the count again. */
    private int failedLogins;

    /** The user can not sign in until this moment; null if not blocked since the last successful login. */
    private Instant blockedUntil;
}