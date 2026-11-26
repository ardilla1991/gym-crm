package com.epam.training.gym.persistence.entity;

import com.epam.training.gym.model.validation.FieldLimits;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;

/**
 * Database row of a user (table "users"): common data of a trainee or a trainer.
 * "user" is a reserved word in PostgreSQL and H2, so the table is called "users".
 * The entity name stays "User", so JPQL queries refer to it as before.
 */
@Entity(name = "User")
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = FieldLimits.NAME_MAX)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = FieldLimits.NAME_MAX)
    private String lastName;

    /** Unique among all users, so a trainee and a trainer can never share a username. */
    @Column(name = "username", nullable = false, unique = true)
    private String username;

    /** A BCrypt hash with its salt. Excluded from toString() so it never ends up in logs. */
    @ToString.Exclude
    @Column(name = "password", nullable = false)
    private String password;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    // data.sql and existing rows do not set this column
    @ColumnDefault("0")
    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;

    @Column(name = "blocked_until")
    private Instant blockedUntil;
}
