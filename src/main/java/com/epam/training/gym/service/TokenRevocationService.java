package com.epam.training.gym.service;

import java.time.Instant;

/** Logout: a signed-out token can not be used again, even before it expires. */
public interface TokenRevocationService {

    void revoke(String username, String tokenId, Instant expiresAt);

    boolean isRevoked(String tokenId);
}
