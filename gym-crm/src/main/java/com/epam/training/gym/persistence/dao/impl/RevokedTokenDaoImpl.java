package com.epam.training.gym.persistence.dao.impl;

import com.epam.training.gym.persistence.dao.RevokedTokenDao;
import com.epam.training.gym.persistence.entity.RevokedTokenEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public class RevokedTokenDaoImpl implements RevokedTokenDao {

    private static final Logger log = LoggerFactory.getLogger(RevokedTokenDaoImpl.class);

    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void save(String tokenId, Instant expiresAt) {
        entityManager.persist(new RevokedTokenEntity(tokenId, expiresAt));
        log.debug("Revoked token saved: id={}", tokenId);
    }

    @Override
    public boolean exists(String tokenId) {
        return entityManager.find(RevokedTokenEntity.class, tokenId) != null;
    }

    @Override
    public void deleteExpired(Instant now) {
        int deleted = entityManager
                .createQuery("DELETE FROM RevokedToken t WHERE t.expiresAt < :now")
                .setParameter("now", now)
                .executeUpdate();
        log.debug("Expired revoked tokens deleted: count={}", deleted);
    }
}
