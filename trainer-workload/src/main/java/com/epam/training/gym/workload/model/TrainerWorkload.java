package com.epam.training.gym.workload.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Monthly summary of the trainings of one trainer. */
@Getter
@Setter
public class TrainerWorkload {

    private final String username;

    private String firstName;

    private String lastName;

    private boolean active;

    private final List<YearWorkload> years = new ArrayList<>();

    public TrainerWorkload(String username) {
        this.username = username;
    }
}
