package com.epam.training.gym.workload.persistence.dao;

import com.epam.training.gym.workload.model.TrainerWorkload;

import java.util.Optional;

public interface TrainerWorkloadDao {

    Optional<TrainerWorkload> findByUsername(String username);

    /** Like findByUsername, but locks the row until the end of the transaction: parallel updates wait for each other. */
    Optional<TrainerWorkload> findByUsernameForUpdate(String username);

    /** Saves a new summary or the changes of an existing one, with its years and months. */
    void save(TrainerWorkload trainer);
}
