package com.epam.training.gym.service.impl;

import com.epam.training.gym.metrics.GymMetrics;
import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Trainee;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.criteria.TraineeTrainingCriteria;
import com.epam.training.gym.persistence.dao.TraineeDao;
import com.epam.training.gym.persistence.dao.TrainerDao;
import com.epam.training.gym.persistence.dao.TrainingDao;
import com.epam.training.gym.service.TraineeService;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import com.epam.training.gym.service.exception.EntityNotFoundException;
import com.epam.training.gym.service.exception.InvalidInputException;
import com.epam.training.gym.service.generator.NewUserDataGenerator;
import com.epam.training.gym.service.validation.EntityValidator;
import com.epam.training.gym.service.validation.TrainingPeriodValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class TraineeServiceImpl extends AbstractProfileService<Trainee>
        implements TraineeService {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private NewUserDataGenerator newUserDataGenerator;
    private EntityValidator entityValidator;
    private GymMetrics gymMetrics;
    private ApplicationEventPublisher eventPublisher;

    public TraineeServiceImpl() {
        super("Trainee");
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setNewUserDataGenerator(NewUserDataGenerator newUserDataGenerator) {
        this.newUserDataGenerator = newUserDataGenerator;
    }

    @Autowired
    public void setEntityValidator(EntityValidator entityValidator) {
        this.entityValidator = entityValidator;
    }

    @Autowired
    public void setGymMetrics(GymMetrics gymMetrics) {
        this.gymMetrics = gymMetrics;
    }

    @Autowired
    public void setEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public Trainee create(Trainee trainee) {
        entityValidator.validate(trainee);
        newUserDataGenerator.fillNewUserData(trainee.getUser());
        Trainee created = traineeDao.save(trainee);
        log.info("Trainee created: id={}, username={}", created.getId(), created.getUser().getUsername());
        gymMetrics.traineeRegistered();

        // The DAO never returns the password; registration returns the generated one to the new user
        created.getUser().setPassword(trainee.getUser().getPassword());
        return created;
    }

    @Override
    protected Optional<Trainee> findByUsername(String username) {
        return traineeDao.findByUsername(username);
    }

    @Override
    protected Optional<Trainee> findProfileByUsername(String username) {
        return traineeDao.findByUsernameWithTrainers(username);
    }

    @Override
    @Transactional
    public Trainee update(String username, Trainee newData) {
        Trainee trainee = getProfileWithDetails(username);
        entityValidator.validate(newData);

        // Only these fields come from the caller; id, username and password stay as they are
        trainee.getUser().setFirstName(newData.getUser().getFirstName());
        trainee.getUser().setLastName(newData.getUser().getLastName());
        trainee.getUser().setActive(newData.getUser().isActive());
        trainee.setDateOfBirth(newData.getDateOfBirth());
        trainee.setAddress(newData.getAddress());

        traineeDao.update(trainee);
        log.info("Trainee profile updated: username={}", username);

        return trainee;
    }

    @Override
    @Transactional
    public void delete(String username) {
        Trainee trainee = getRequiredProfile(username);
        // The trainings are deleted with the trainee: the workload of their trainers must be reduced
        List<Training> trainings = trainingDao.findTraineeTrainings(username, TraineeTrainingCriteria.builder().build());
        traineeDao.delete(trainee);
        trainings.forEach(training -> eventPublisher.publishEvent(new TrainingWorkloadEvent(training, ActionType.DELETE)));
        log.info("Trainee deleted: username={}", username);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(String username, TraineeTrainingCriteria criteria) {
        getRequiredProfile(username);
        TraineeTrainingCriteria filters = criteria != null ? criteria : TraineeTrainingCriteria.builder().build();
        TrainingPeriodValidator.validate(filters.fromDate(), filters.toDate());
        List<Training> trainings = trainingDao.findTraineeTrainings(username, filters);
        log.info("Trainee trainings found: username={}, count={}", username, trainings.size());

        return trainings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(String username) {
        getRequiredProfile(username);
        List<Trainer> trainers = trainerDao.findActiveNotAssignedToTrainee(username);
        log.info("Unassigned trainers found: username={}, count={}", username, trainers.size());

        return trainers;
    }

    @Override
    @Transactional
    public List<Trainer> updateTrainers(String username, List<String> trainerUsernames) {
        Trainee trainee = getRequiredProfile(username);

        Set<String> requested = validTrainerUsernames(trainerUsernames);
        List<Trainer> trainers = trainerDao.findByUsernames(requested);
        if (trainers.size() != requested.size()) {
            trainers.forEach(trainer -> requested.remove(trainer.getUser().getUsername()));
            throw new EntityNotFoundException("Trainer", requested);
        }

        traineeDao.replaceTrainers(trainee, trainers);
        log.info("Trainee trainers updated: username={}, trainers={}", username, trainerUsernames);

        return trainers;
    }

    /** The list must not be null or empty and must have no blank or repeated usernames. */
    private static Set<String> validTrainerUsernames(List<String> trainerUsernames) {
        if (trainerUsernames == null || trainerUsernames.isEmpty()) {
            throw new InvalidInputException("Trainers list must not be empty");
        }
        if (trainerUsernames.stream().anyMatch(username -> username == null || username.isBlank())) {
            throw new InvalidInputException("Trainer username must not be blank");
        }
        Set<String> unique = new HashSet<>(trainerUsernames);
        if (unique.size() != trainerUsernames.size()) {
            throw new InvalidInputException("Trainer usernames must not repeat: " + trainerUsernames);
        }
        return unique;
    }
}
