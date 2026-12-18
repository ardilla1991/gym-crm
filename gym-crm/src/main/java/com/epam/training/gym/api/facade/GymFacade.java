package com.epam.training.gym.api.facade;

import com.epam.training.gym.model.Trainee;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.TrainingType;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.model.criteria.TraineeTrainingCriteria;
import com.epam.training.gym.model.criteria.TrainerTrainingCriteria;
import com.epam.training.gym.service.TokenRevocationService;
import com.epam.training.gym.service.TraineeService;
import com.epam.training.gym.service.TrainerService;
import com.epam.training.gym.service.TrainingService;
import com.epam.training.gym.service.UserService;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Single entry point to the gym CRM: delegates every call to the matching service.
 * Contains no business logic of its own.
 */
@Component
public class GymFacade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final UserService userService;
    private final TokenRevocationService tokenRevocationService;

    public GymFacade(TraineeService traineeService,
                     TrainerService trainerService,
                     TrainingService trainingService,
                     UserService userService,
                     TokenRevocationService tokenRevocationService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.userService = userService;
        this.tokenRevocationService = tokenRevocationService;
    }

    public Trainee createTrainee(Trainee trainee) {
        return traineeService.create(trainee);
    }

    public boolean matchTraineeCredentials(Credentials credentials) {
        return traineeService.matchCredentials(credentials);
    }

    public boolean matchTrainerCredentials(Credentials credentials) {
        return trainerService.matchCredentials(credentials);
    }

    public void changeTraineeActiveStatus(String username, boolean active) {
        traineeService.changeActiveStatus(username, active);
    }

    public void changeTrainerActiveStatus(String username, boolean active) {
        trainerService.changeActiveStatus(username, active);
    }

    public Trainee getTraineeProfile(String username) {
        return traineeService.getProfile(username);
    }

    public Trainer getTrainerProfile(String username) {
        return trainerService.getProfile(username);
    }

    public Trainer createTrainer(Trainer trainer) {
        return trainerService.create(trainer);
    }

    public Trainee updateTrainee(String username, Trainee newData) {
        return traineeService.update(username, newData);
    }

    public Trainer updateTrainer(String username, Trainer newData) {
        return trainerService.update(username, newData);
    }

    public void deleteTrainee(String username) {
        traineeService.delete(username);
    }

    public List<Training> getTraineeTrainings(String username, TraineeTrainingCriteria criteria) {
        return traineeService.getTrainings(username, criteria);
    }

    public List<Training> getTrainerTrainings(String username, TrainerTrainingCriteria criteria) {
        return trainerService.getTrainings(username, criteria);
    }

    public Training addTraining(String traineeUsername, String trainerUsername, Training training) {
        return trainingService.addTraining(traineeUsername, trainerUsername, training);
    }

    public List<Trainer> getUnassignedTrainers(String username) {
        return traineeService.getUnassignedTrainers(username);
    }

    public List<Trainer> updateTraineeTrainers(String username, List<String> trainerUsernames) {
        return traineeService.updateTrainers(username, trainerUsernames);
    }

    public void changePassword(Credentials credentials, String newPassword) {
        userService.changePassword(credentials, newPassword);
    }

    public Optional<Long> findUserId(String username) {
        return userService.findId(username);
    }

    public boolean isUserBlocked(String username) {
        return userService.isBlocked(username);
    }

    public void loginFailed(String username) {
        userService.loginFailed(username);
    }

    public void loginSucceeded(String username) {
        userService.loginSucceeded(username);
    }

    public void revokeToken(String username, String tokenId, Instant expiresAt) {
        tokenRevocationService.revoke(username, tokenId, expiresAt);
    }

    public boolean isTokenRevoked(String tokenId) {
        return tokenRevocationService.isRevoked(tokenId);
    }

    public List<TrainingType> getTrainingTypes() {
        return trainingService.getTrainingTypes();
    }

}
