package com.epam.training.gym.workload.api.mapper;

import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.model.ActionType;
import com.epam.training.gym.workload.model.WorkloadChange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkloadMapperTest {

    @Test
    void toModel_copiesEveryField() {
        WorkloadRequest request = new WorkloadRequest("John.Smith", "John", "Smith", true,
                LocalDate.of(2026, 12, 3), 60, ActionType.DELETE);

        WorkloadChange change = WorkloadMapper.toModel(request);

        assertEquals(new WorkloadChange("John.Smith", "John", "Smith", true,
                LocalDate.of(2026, 12, 3), 60, ActionType.DELETE), change);
    }
}
