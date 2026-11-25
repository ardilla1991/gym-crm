package com.epam.training.gym.api.rest.controller;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.api.rest.ApiPaths;
import com.epam.training.gym.api.rest.auth.AccessChecker;
import com.epam.training.gym.api.rest.controller.api.TrainingApiDocs;
import com.epam.training.gym.api.rest.dto.AddTrainingRequest;
import com.epam.training.gym.api.rest.mapper.TrainingMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

/** Training endpoints. Swagger docs: TrainingApiDocs. */
@RestController
@RequestMapping(ApiPaths.TRAININGS)
public class TrainingController implements TrainingApiDocs {

    private final GymFacade facade;

    public TrainingController(GymFacade facade) {
        this.facade = facade;
    }

    @Override
    @PostMapping
    public void add(Principal principal, @Valid @RequestBody AddTrainingRequest request) {
        AccessChecker.requireOwner(principal, request.traineeUsername());
        facade.addTraining(request.traineeUsername(), request.trainerUsername(), TrainingMapper.toModel(request));
    }
}
