package com.epam.training.gym.service.impl;

import com.epam.training.gym.persistence.dao.RevokedTokenDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TokenRevocationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-26T10:00:00Z");

    @Mock
    private RevokedTokenDao revokedTokenDao;

    @InjectMocks
    private TokenRevocationServiceImpl tokenRevocationService;

    @BeforeEach
    void stopTheClock() {
        tokenRevocationService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void revoke_removesExpiredTokensThenSavesThisOne() {
        Instant expiresAt = NOW.plusSeconds(3600);

        tokenRevocationService.revoke("Emily.Johnson", "token-id", expiresAt);

        InOrder order = inOrder(revokedTokenDao);
        order.verify(revokedTokenDao).deleteExpired(NOW);
        order.verify(revokedTokenDao).save("token-id", expiresAt);
    }

    @Test
    void isRevoked_returnsDaoResult() {
        when(revokedTokenDao.exists("token-id")).thenReturn(true);

        assertTrue(tokenRevocationService.isRevoked("token-id"));
    }
}
