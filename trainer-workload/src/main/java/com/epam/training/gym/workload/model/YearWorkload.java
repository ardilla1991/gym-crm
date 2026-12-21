package com.epam.training.gym.workload.model;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class YearWorkload {

    private final int year;

    private final List<MonthWorkload> months = new ArrayList<>();

    public YearWorkload(int year) {
        this.year = year;
    }
}
