package com.epam.training.gym.service.impl;

import com.epam.training.gym.persistence.dao.RevokedTokenDao;
import com.epam.training.gym.service.TokenRevocationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class TokenRevocationServiceImpl implements TokenRevocationService {

    private static final Logger log = LoggerFactory.getLogger(TokenRevocationServiceImpl.class);

    private RevokedTokenDao revokedTokenDao;
    private Clock clock;

    @Autowired
    public void setRevokedTokenDao(RevokedTokenDao revokedTokenDao) {
        this.revokedTokenDao = revokedTokenDao;
    }

    @Autowired
    public void setClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    @Transactional
    public void revoke(String username, String tokenId, Instant expiresAt) {
        // Cleaned on each logout, so the table keeps only the tokens that are still valid
        revokedTokenDao.deleteExpired(clock.instant());
        revokedTokenDao.save(tokenId, expiresAt);
        log.info("User signed out: username={}", username);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isRevoked(String tokenId) {
        return revokedTokenDao.exists(tokenId);
    }
}
