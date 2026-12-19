package com.epam.training.gym.service.impl;

import com.epam.training.gym.metrics.GymMetrics;
import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Trainee;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.TrainingType;
import com.epam.training.gym.persistence.dao.TraineeDao;
import com.epam.training.gym.persistence.dao.TrainerDao;
import com.epam.training.gym.persistence.dao.TrainingDao;
import com.epam.training.gym.persistence.dao.TrainingTypeDao;
import com.epam.training.gym.service.TraineeService;
import com.epam.training.gym.service.TrainingService;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import com.epam.training.gym.service.exception.EntityNotFoundException;
import com.epam.training.gym.service.exception.InvalidStateException;
import com.epam.training.gym.service.validation.EntityValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrainingServiceImpl implements TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingServiceImpl.class);

    private TraineeService traineeService;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private TrainingTypeDao trainingTypeDao;
    private EntityValidator entityValidator;
    private GymMetrics gymMetrics;
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    public void setTraineeService(TraineeService traineeService) {
        this.traineeService = traineeService;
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
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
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
    public Training addTraining(String traineeUsername, String trainerUsername, Training training) {
        Trainee trainee = traineeService.getRequiredProfile(traineeUsername);
        Trainer trainer = trainerDao.findByUsername(trainerUsername)
                .orElseThrow(() -> new EntityNotFoundException("Trainer", trainerUsername));
        if (!trainer.getUser().isActive()) {
            throw new InvalidStateException("Trainer " + trainerUsername + " is not active");
        }
        // The request has no training type: a training has the type of the trainer's specialization.
        // The model is validated complete: with the trainee, the trainer and the type found above
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(trainer.getSpecialization());
        entityValidator.validate(training);

        // A trainee who trains with a trainer has this trainer in the list
        traineeDao.addTrainer(trainee, trainer);
        Training saved = trainingDao.save(training);
        log.info("Training added: id={}, trainee={}, trainer={}", saved.getId(), traineeUsername, trainerUsername);
        gymMetrics.trainingAdded();
        eventPublisher.publishEvent(new TrainingWorkloadEvent(training, ActionType.ADD));

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingType> getTrainingTypes() {
        List<TrainingType> trainingTypes = trainingTypeDao.findAll();
        log.info("Training types found: count={}", trainingTypes.size());

        return trainingTypes;
    }
}
