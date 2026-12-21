package com.epam.training.gym.persistence.dao;

import java.time.Instant;

public interface RevokedTokenDao {

    void save(String tokenId, Instant expiresAt);

    boolean exists(String tokenId);

    void deleteExpired(Instant now);
}
