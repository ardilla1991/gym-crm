package com.epam.training.gym.workload.persistence.mapper;

import com.epam.training.gym.workload.model.MonthWorkload;
import com.epam.training.gym.workload.model.TrainerWorkload;
import com.epam.training.gym.workload.model.YearWorkload;
import com.epam.training.gym.workload.persistence.entity.MonthWorkloadEntity;
import com.epam.training.gym.workload.persistence.entity.TrainerWorkloadEntity;
import com.epam.training.gym.workload.persistence.entity.YearWorkloadEntity;

public final class TrainerWorkloadEntityMapper {

    private TrainerWorkloadEntityMapper() {
    }

    public static TrainerWorkload toModel(TrainerWorkloadEntity entity) {
        TrainerWorkload model = new TrainerWorkload(entity.getUsername());
        model.setFirstName(entity.getFirstName());
        model.setLastName(entity.getLastName());
        model.setActive(entity.isActive());
        for (YearWorkloadEntity yearEntity : entity.getYears()) {
            YearWorkload year = new YearWorkload(yearEntity.getYear());
            for (MonthWorkloadEntity monthEntity : yearEntity.getMonths()) {
                year.getMonths().add(new MonthWorkload(monthEntity.getMonth(), monthEntity.getDuration()));
            }
            model.getYears().add(year);
        }
        return model;
    }

    /** Copies the model into the entity: existing years and months are updated, missing ones are added. */
    public static void copyToEntity(TrainerWorkload model, TrainerWorkloadEntity entity) {
        entity.setFirstName(model.getFirstName());
        entity.setLastName(model.getLastName());
        entity.setActive(model.isActive());
        for (YearWorkload year : model.getYears()) {
            YearWorkloadEntity yearEntity = entity.getYears().stream()
                    .filter(y -> y.getYear() == year.getYear())
                    .findFirst()
                    .orElseGet(() -> {
                        YearWorkloadEntity created = new YearWorkloadEntity(year.getYear());
                        entity.getYears().add(created);
                        return created;
                    });
            for (MonthWorkload month : year.getMonths()) {
                MonthWorkloadEntity monthEntity = yearEntity.getMonths().stream()
                        .filter(m -> m.getMonth() == month.getMonth())
                        .findFirst()
                        .orElseGet(() -> {
                            MonthWorkloadEntity created = new MonthWorkloadEntity(month.getMonth());
                            yearEntity.getMonths().add(created);
                            return created;
                        });
                monthEntity.setDuration(month.getDuration());
            }
        }
    }
}
