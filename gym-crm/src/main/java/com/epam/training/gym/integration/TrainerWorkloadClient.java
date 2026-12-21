package com.epam.training.gym.integration;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** The trainer-workload microservice, found by its name in Eureka. */
@FeignClient(name = "trainer-workload", fallbackFactory = TrainerWorkloadClientFallbackFactory.class)
public interface TrainerWorkloadClient {

    @PostMapping("/api/v1/workloads")
    void updateWorkload(@RequestBody WorkloadRequest request);
}
