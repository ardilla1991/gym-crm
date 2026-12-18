package com.epam.training.gym.api.facade;

import com.epam.training.gym.model.*;
import com.epam.training.gym.model.auth.Credentials;
import com.epam.training.gym.model.criteria.TraineeTrainingCriteria;
import com.epam.training.gym.model.criteria.TrainerTrainingCriteria;
import com.epam.training.gym.service.TokenRevocationService;
import com.epam.training.gym.service.TraineeService;
import com.epam.training.gym.service.TrainerService;
import com.epam.training.gym.service.TrainingService;
import com.epam.training.gym.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The facade only delegates, so every test checks that the call reaches the right service.
 */
@ExtendWith(MockitoExtension.class)
public class GymFacadeTest {

    private static final String USERNAME = "John.Smith";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, "abcdefghij");
    private static final String NEW_PASSWORD = "newPass123";
    private static final String OTHER_USERNAME = "Mary.Jones";

    @Mock
    private TraineeService traineeService;

    @Mock
    private TrainerService trainerService;

    @Mock
    private TrainingService trainingService;

    @Mock
    private UserService userService;

    @Mock
    private TokenRevocationService tokenRevocationService;

    private GymFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService, userService, tokenRevocationService);
    }

    // ---------- Trainee ----------

    @Test
    void createTrainee_delegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.create(trainee)).thenReturn(trainee);

        assertSame(trainee, facade.createTrainee(trainee));
    }

    @Test
    void matchTraineeCredentials_returnsServiceResult() {
        when(traineeService.matchCredentials(CREDENTIALS)).thenReturn(true);

        assertTrue(facade.matchTraineeCredentials(CREDENTIALS));
    }

    @Test
    void changeTraineeActiveStatus_delegatesToService() {
        facade.changeTraineeActiveStatus(USERNAME, false);

        verify(traineeService).changeActiveStatus(USERNAME, false);
    }

    // ---------- Trainer ----------

    @Test
    void createTrainer_delegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.create(trainer)).thenReturn(trainer);

        assertSame(trainer, facade.createTrainer(trainer));
    }

    @Test
    void matchTrainerCredentials_returnsServiceResult() {
        when(trainerService.matchCredentials(CREDENTIALS)).thenReturn(false);

        assertFalse(facade.matchTrainerCredentials(CREDENTIALS));
    }

    @Test
    void changeTrainerActiveStatus_delegatesToService() {
        facade.changeTrainerActiveStatus(USERNAME, true);

        verify(trainerService).changeActiveStatus(USERNAME, true);
    }

    // ---------- profiles ----------

    @Test
    void getTraineeProfile_returnsServiceResult() {
        Trainee trainee = new Trainee();
        when(traineeService.getProfile(OTHER_USERNAME)).thenReturn(trainee);

        assertSame(trainee, facade.getTraineeProfile(OTHER_USERNAME));
    }

    @Test
    void getTrainerProfile_returnsServiceResult() {
        Trainer trainer = new Trainer();
        when(trainerService.getProfile(OTHER_USERNAME)).thenReturn(trainer);

        assertSame(trainer, facade.getTrainerProfile(OTHER_USERNAME));
    }

// ---------- update, delete ----------

    @Test
    void updateTrainee_returnsServiceResult() {
        Trainee newData = new Trainee();
        Trainee updated = new Trainee();
        when(traineeService.update(USERNAME, newData)).thenReturn(updated);

        assertSame(updated, facade.updateTrainee(USERNAME, newData));
    }

    @Test
    void updateTrainer_returnsServiceResult() {
        Trainer newData = new Trainer();
        Trainer updated = new Trainer();
        when(trainerService.update(USERNAME, newData)).thenReturn(updated);

        assertSame(updated, facade.updateTrainer(USERNAME, newData));
    }

    @Test
    void deleteTrainee_delegatesToService() {
        facade.deleteTrainee(USERNAME);

        verify(traineeService).delete(USERNAME);
    }

// ---------- trainings ----------

    @Test
    void getTraineeTrainings_returnsServiceResult() {
        TraineeTrainingCriteria criteria = TraineeTrainingCriteria.builder().build();
        List<Training> trainings = List.of(new Training());
        when(traineeService.getTrainings(USERNAME, criteria)).thenReturn(trainings);

        assertSame(trainings, facade.getTraineeTrainings(USERNAME, criteria));
    }

    @Test
    void getTrainerTrainings_returnsServiceResult() {
        TrainerTrainingCriteria criteria = TrainerTrainingCriteria.builder().build();
        List<Training> trainings = List.of(new Training());
        when(trainerService.getTrainings(USERNAME, criteria)).thenReturn(trainings);

        assertSame(trainings, facade.getTrainerTrainings(USERNAME, criteria));
    }

    @Test
    void addTraining_returnsServiceResult() {
        Training training = new Training();
        when(trainingService.addTraining(USERNAME, "Anna.Lee", training)).thenReturn(training);

        assertSame(training, facade.addTraining(USERNAME, "Anna.Lee", training));
    }

// ---------- trainee's trainers ----------

    @Test
    void getUnassignedTrainers_returnsServiceResult() {
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.getUnassignedTrainers(USERNAME)).thenReturn(trainers);

        assertSame(trainers, facade.getUnassignedTrainers(USERNAME));
    }

    @Test
    void updateTraineeTrainers_returnsServiceResult() {
        List<String> usernames = List.of("Anna.Lee");
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.updateTrainers(USERNAME, usernames)).thenReturn(trainers);

        assertSame(trainers, facade.updateTraineeTrainers(USERNAME, usernames));
    }

    @Test
    void changePassword_delegatesToUserService() {
        facade.changePassword(CREDENTIALS, NEW_PASSWORD);

        verify(userService).changePassword(CREDENTIALS, NEW_PASSWORD);
    }

    @Test
    void getTrainingTypes_returnsServiceResult() {
        List<TrainingType> types = List.of(new TrainingType(2L, TrainingTypeName.YOGA));
        when(trainingService.getTrainingTypes()).thenReturn(types);

        assertSame(types, facade.getTrainingTypes());
    }

    @Test
    void isUserBlocked_returnsServiceResult() {
        when(userService.isBlocked(USERNAME)).thenReturn(true);

        assertTrue(facade.isUserBlocked(USERNAME));
    }

    @Test
    void loginFailed_delegatesToService() {
        facade.loginFailed(USERNAME);

        verify(userService).loginFailed(USERNAME);
    }

    @Test
    void loginSucceeded_delegatesToService() {
        facade.loginSucceeded(USERNAME);

        verify(userService).loginSucceeded(USERNAME);
    }

    @Test
    void revokeToken_delegatesToService() {
        Instant expiresAt = Instant.parse("2026-11-26T11:00:00Z");

        facade.revokeToken(USERNAME, "token-id", expiresAt);

        verify(tokenRevocationService).revoke(USERNAME, "token-id", expiresAt);
    }

    @Test
    void isTokenRevoked_returnsServiceResult() {
        when(tokenRevocationService.isRevoked("token-id")).thenReturn(true);

        assertTrue(facade.isTokenRevoked("token-id"));
    }

    @Test
    void findUserId_returnsServiceResult() {
        when(userService.findId(USERNAME)).thenReturn(Optional.of(7L));

        assertEquals(Optional.of(7L), facade.findUserId(USERNAME));
    }
}
