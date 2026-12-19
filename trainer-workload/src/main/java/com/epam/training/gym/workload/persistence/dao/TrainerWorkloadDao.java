package com.epam.training.gym.workload.persistence.dao;

import com.epam.training.gym.workload.model.TrainerWorkload;

import java.util.Optional;

public interface TrainerWorkloadDao {

    Optional<TrainerWorkload> findByUsername(String username);

    /** Saves a new summary or the changes of an existing one, with its years and months. */
    void save(TrainerWorkload trainer);
}
