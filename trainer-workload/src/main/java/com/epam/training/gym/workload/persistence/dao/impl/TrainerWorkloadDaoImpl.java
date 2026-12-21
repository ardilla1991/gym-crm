package com.epam.training.gym.workload.persistence.dao.impl;

import com.epam.training.gym.workload.model.TrainerWorkload;
import com.epam.training.gym.workload.persistence.dao.TrainerWorkloadDao;
import com.epam.training.gym.workload.persistence.entity.TrainerWorkloadEntity;
import com.epam.training.gym.workload.persistence.mapper.TrainerWorkloadEntityMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class TrainerWorkloadDaoImpl implements TrainerWorkloadDao {

    private EntityManager entityManager;

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<TrainerWorkload> findByUsername(String username) {
        return Optional.ofNullable(entityManager.find(TrainerWorkloadEntity.class, username))
                .map(TrainerWorkloadEntityMapper::toModel);
    }


    @Override
    public Optional<TrainerWorkload> findByUsernameForUpdate(String username) {
        return Optional.ofNullable(entityManager.find(TrainerWorkloadEntity.class, username, LockModeType.PESSIMISTIC_WRITE))
                .map(TrainerWorkloadEntityMapper::toModel);
    }
    @Override
    public void save(TrainerWorkload trainer) {
        TrainerWorkloadEntity entity = entityManager.find(TrainerWorkloadEntity.class, trainer.getUsername());
        if (entity == null) {
            entity = new TrainerWorkloadEntity(trainer.getUsername());
            TrainerWorkloadEntityMapper.copyToEntity(trainer, entity);
            entityManager.persist(entity);
        } else {
            TrainerWorkloadEntityMapper.copyToEntity(trainer, entity);
        }
    }
}
