package com.epam.training.gym.workload.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/** Training summary duration of one month, in minutes. */
@Getter
@Setter
@AllArgsConstructor
public class MonthWorkload {

    /** Month number, 1-12. */
    private int month;

    private int duration;
}
