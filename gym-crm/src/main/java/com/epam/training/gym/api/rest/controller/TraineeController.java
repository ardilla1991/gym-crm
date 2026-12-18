package com.epam.training.gym.api.rest.controller;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.api.rest.ApiPaths;
import com.epam.training.gym.api.rest.auth.AccessChecker;
import com.epam.training.gym.api.rest.auth.JwtService;
import com.epam.training.gym.api.rest.controller.api.TraineeApiDocs;
import com.epam.training.gym.api.rest.dto.*;
import com.epam.training.gym.api.rest.mapper.TraineeMapper;
import com.epam.training.gym.api.rest.mapper.TrainerMapper;
import com.epam.training.gym.api.rest.mapper.TrainingMapper;
import com.epam.training.gym.model.Trainee;
import com.epam.training.gym.model.TrainingTypeName;
import com.epam.training.gym.model.criteria.TraineeTrainingCriteria;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/** Trainee endpoints: registration, profile, trainers and trainings of a trainee. Swagger docs: TraineeApiDocs. */
@RestController
@RequestMapping(ApiPaths.TRAINEES)
public class TraineeController implements TraineeApiDocs {

    private final GymFacade facade;
    private final JwtService jwtService;

    public TraineeController(GymFacade facade, JwtService jwtService) {
        this.facade = facade;
        this.jwtService = jwtService;
    }

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee created = facade.createTrainee(TraineeMapper.toModel(request));
        String username = created.getUser().getUsername();
        return new RegistrationResponse(username, created.getUser().getPassword(), jwtService.createToken(username));
    }

    @Override
    @GetMapping("/{username}")
    public TraineeProfileResponse getProfile(@PathVariable("username") String username) {
        return TraineeMapper.toProfileResponse(facade.getTraineeProfile(username));
    }

    @Override
    @PutMapping("/{username}")
    public TraineeProfileResponse update(Principal principal,
                                         @PathVariable("username") String username,
                                         @Valid @RequestBody UpdateTraineeRequest request) {
        AccessChecker.requireOwner(principal, username);
        Trainee updated = facade.updateTrainee(username, TraineeMapper.toModel(request));

        return TraineeMapper.toProfileResponse(updated);
    }

    @Override
    @DeleteMapping("/{username}")
    public void delete(Principal principal, @PathVariable("username") String username) {
        AccessChecker.requireOwner(principal, username);
        facade.deleteTrainee(username);
    }

    @Override
    @GetMapping("/{username}/unassigned-trainers")
    public List<TrainerSummary> getUnassignedTrainers(Principal principal,
                                                      @PathVariable("username") String username) {
        AccessChecker.requireOwner(principal, username);
        return TrainerMapper.toSummaries(facade.getUnassignedTrainers(username));
    }

    @Override
    @PutMapping("/{username}/trainers")
    public List<TrainerSummary> updateTrainers(Principal principal,
                                               @PathVariable("username") String username,
                                               @Valid @RequestBody UpdateTraineeTrainersRequest request) {
        AccessChecker.requireOwner(principal, username);
        return TrainerMapper.toSummaries(facade.updateTraineeTrainers(username, request.trainerUsernames()));
    }

    @Override
    @GetMapping("/{username}/trainings")
    public List<TraineeTrainingResponse> getTrainings(
            Principal principal,
            @PathVariable("username") String username,
            @RequestParam(name = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(name = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(name = "trainerName", required = false) String trainerName,
            @RequestParam(name = "trainingType", required = false) TrainingTypeName trainingType) {
        AccessChecker.requireOwner(principal, username);
        var criteria = new TraineeTrainingCriteria(periodFrom, periodTo, trainerName, trainingType);

        return TrainingMapper.toTraineeTrainingResponses(facade.getTraineeTrainings(username, criteria));
    }

    @Override
    @PatchMapping("/{username}/active")
    public void changeActiveStatus(Principal principal,
                                   @PathVariable("username") String username,
                                   @Valid @RequestBody ActivationRequest request) {
        AccessChecker.requireOwner(principal, username);
        facade.changeTraineeActiveStatus(username, request.isActive());
    }
}
