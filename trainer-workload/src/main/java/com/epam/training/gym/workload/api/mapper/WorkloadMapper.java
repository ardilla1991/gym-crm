package com.epam.training.gym.workload.api.mapper;

import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.model.WorkloadChange;

public final class WorkloadMapper {

    private WorkloadMapper() {
    }

    public static WorkloadChange toModel(WorkloadRequest request) {
        return new WorkloadChange(request.username(), request.firstName(), request.lastName(), request.isActive(),
                request.trainingDate(), request.trainingDuration(), request.actionType());
    }
}
