package com.epam.training.gym.workload.service.exception;

public class WorkloadNotFoundException extends RuntimeException {

    public WorkloadNotFoundException(String username) {
        super("Workload of trainer " + username + " not found");
    }
}
