package com.epam.training.gym.persistence.dao.impl;

import com.epam.training.gym.model.User;
import com.epam.training.gym.persistence.dao.UserDao;
import com.epam.training.gym.persistence.entity.UserEntity;
import com.epam.training.gym.persistence.mapper.UserEntityMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserDaoImpl implements UserDao {

    private static final Logger log = LoggerFactory.getLogger(UserDaoImpl.class);

    private EntityManager entityManager;
    private PasswordEncoder passwordEncoder;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<String> findUsernamesStartingWith(String prefix) {
        return entityManager
                .createQuery("SELECT u.username FROM User u WHERE u.username LIKE :prefix", String.class)
                .setParameter("prefix", prefix + "%")
                .getResultList();
    }

    @Override
    public boolean matchesPassword(String username, String password) {
        return entityManager
                .createQuery("SELECT u.password FROM User u WHERE u.username = :username", String.class)
                .setParameter("username", username)
                .getResultList()
                .stream()
                .anyMatch(hash -> passwordEncoder.matches(password, hash));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return entityManager
                .createQuery("SELECT u FROM User u WHERE u.username = :username", UserEntity.class)
                .setParameter("username", username)
                .getResultStream()
                .findFirst()
                .map(UserEntityMapper::toModel);
    }

    @Override
    public Optional<User> findByUsernameForUpdate(String username) {
        return entityManager
                .createQuery("SELECT u FROM User u WHERE u.username = :username", UserEntity.class)
                .setParameter("username", username)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .findFirst()
                .map(UserEntityMapper::toModel);
    }

    @Override
    public void updatePassword(User user, String newPassword) {
        entityManager.find(UserEntity.class, user.getId()).setPassword(passwordEncoder.encode(newPassword));
        log.debug("User password updated: id={}", user.getId());
    }

    @Override
    public void updateActive(User user) {
        entityManager.find(UserEntity.class, user.getId()).setActive(user.isActive());
        log.debug("User active status updated: id={}, active={}", user.getId(), user.isActive());
    }

    @Override
    public void updateLoginAttempts(User user) {
        UserEntity entity = entityManager.find(UserEntity.class, user.getId());
        entity.setFailedLogins(user.getFailedLogins());
        entity.setBlockedUntil(user.getBlockedUntil());
        log.debug("User login attempts updated: id={}, failedLogins={}, blockedUntil={}",
                user.getId(), user.getFailedLogins(), user.getBlockedUntil());
    }
}
