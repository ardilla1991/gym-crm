package com.epam.training.gym.workload.api.controller;

import com.epam.training.gym.workload.api.ApiPaths;
import com.epam.training.gym.workload.api.controller.api.WorkloadApiDocs;
import com.epam.training.gym.workload.api.dto.MonthlyWorkloadResponse;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.api.mapper.WorkloadMapper;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.WORKLOADS)
public class WorkloadController implements WorkloadApiDocs {

    private final TrainerWorkloadService service;

    public WorkloadController(TrainerWorkloadService service) {
        this.service = service;
    }

    @Override
    @PostMapping
    public void update(@Valid @RequestBody WorkloadRequest request) {
        service.update(WorkloadMapper.toModel(request));
    }

    @Override
    @GetMapping("/{username}/{year}/{month}")
    public MonthlyWorkloadResponse getMonthly(@PathVariable String username, @PathVariable int year,
                                              @PathVariable int month) {
        return new MonthlyWorkloadResponse(username, year, month, service.getMonthlyDuration(username, year, month));
    }
}
