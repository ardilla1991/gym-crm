package com.epam.training.gym.persistence.dao.impl;

import com.epam.training.gym.persistence.dao.RevokedTokenDao;
import com.epam.training.gym.persistence.dao.TestJpaConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(TestJpaConfig.class)
@Transactional
public class RevokedTokenDaoImplTest {

    private static final Instant NOW = Instant.parse("2026-11-26T10:00:00Z");

    @Autowired
    private RevokedTokenDao revokedTokenDao;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void save_thenExists() {
        revokedTokenDao.save("token-id", NOW.plusSeconds(3600));
        flushAndClear();

        assertTrue(revokedTokenDao.exists("token-id"));
        assertFalse(revokedTokenDao.exists("other-id"));
    }

    @Test
    void deleteExpired_removesOnlyTokensExpiredBeforeNow() {
        revokedTokenDao.save("expired", NOW.minusSeconds(1));
        revokedTokenDao.save("valid", NOW.plusSeconds(1));
        flushAndClear();

        revokedTokenDao.deleteExpired(NOW);
        flushAndClear();

        assertFalse(revokedTokenDao.exists("expired"));
        assertTrue(revokedTokenDao.exists("valid"));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
