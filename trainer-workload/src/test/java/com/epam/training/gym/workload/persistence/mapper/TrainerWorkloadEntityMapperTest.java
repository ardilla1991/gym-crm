package com.epam.training.gym.workload.persistence.mapper;

import com.epam.training.gym.workload.model.MonthWorkload;
import com.epam.training.gym.workload.model.TrainerWorkload;
import com.epam.training.gym.workload.model.YearWorkload;
import com.epam.training.gym.workload.persistence.entity.MonthWorkloadEntity;
import com.epam.training.gym.workload.persistence.entity.TrainerWorkloadEntity;
import com.epam.training.gym.workload.persistence.entity.YearWorkloadEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadEntityMapperTest {

    @Test
    void toModel_copiesTrainerYearsAndMonths() {
        TrainerWorkloadEntity entity = entityWithMonth(2026, 12, 60);
        entity.setFirstName("John");
        entity.setLastName("Smith");
        entity.setActive(true);

        TrainerWorkload model = TrainerWorkloadEntityMapper.toModel(entity);

        assertEquals("John.Smith", model.getUsername());
        assertEquals("John", model.getFirstName());
        assertEquals("Smith", model.getLastName());
        assertTrue(model.isActive());
        assertEquals(1, model.getYears().size());
        assertEquals(2026, model.getYears().get(0).getYear());
        assertEquals(12, model.getYears().get(0).getMonths().get(0).getMonth());
        assertEquals(60, model.getYears().get(0).getMonths().get(0).getDuration());
    }

    @Test
    void copyToEntity_newYearAndMonth_areAdded() {
        TrainerWorkload model = modelWithMonth(2026, 12, 45);
        model.setFirstName("Jane");
        TrainerWorkloadEntity entity = new TrainerWorkloadEntity("John.Smith");

        TrainerWorkloadEntityMapper.copyToEntity(model, entity);

        assertEquals("Jane", entity.getFirstName());
        assertFalse(entity.isActive());
        assertEquals(45, entity.getYears().get(0).getMonths().get(0).getDuration());
    }

    @Test
    void copyToEntity_existingMonth_isUpdatedNotDuplicated() {
        TrainerWorkloadEntity entity = entityWithMonth(2026, 12, 60);
        MonthWorkloadEntity month = entity.getYears().get(0).getMonths().get(0);

        TrainerWorkloadEntityMapper.copyToEntity(modelWithMonth(2026, 12, 25), entity);

        assertEquals(1, entity.getYears().size());
        assertEquals(1, entity.getYears().get(0).getMonths().size());
        assertEquals(25, month.getDuration());
    }

    @Test
    void copyToEntity_anotherMonth_isAddedToTheYear() {
        TrainerWorkloadEntity entity = entityWithMonth(2026, 12, 60);

        TrainerWorkloadEntityMapper.copyToEntity(modelWithMonth(2026, 11, 30), entity);

        assertEquals(1, entity.getYears().size());
        assertEquals(2, entity.getYears().get(0).getMonths().size());
    }

    private static TrainerWorkloadEntity entityWithMonth(int year, int month, int duration) {
        TrainerWorkloadEntity entity = new TrainerWorkloadEntity("John.Smith");
        YearWorkloadEntity yearEntity = new YearWorkloadEntity(year);
        MonthWorkloadEntity monthEntity = new MonthWorkloadEntity(month);
        monthEntity.setDuration(duration);
        yearEntity.getMonths().add(monthEntity);
        entity.getYears().add(yearEntity);
        return entity;
    }

    private static TrainerWorkload modelWithMonth(int year, int month, int duration) {
        TrainerWorkload model = new TrainerWorkload("John.Smith");
        YearWorkload yearModel = new YearWorkload(year);
        yearModel.getMonths().add(new MonthWorkload(month, duration));
        model.getYears().add(yearModel);
        return model;
    }
}
