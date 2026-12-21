package com.epam.training.gym.workload.service;

import com.epam.training.gym.workload.model.ActionType;
import com.epam.training.gym.workload.model.MonthWorkload;
import com.epam.training.gym.workload.model.TrainerWorkload;
import com.epam.training.gym.workload.model.WorkloadChange;
import com.epam.training.gym.workload.model.YearWorkload;
import com.epam.training.gym.workload.persistence.dao.TrainerWorkloadDao;
import com.epam.training.gym.workload.service.exception.InvalidInputException;
import com.epam.training.gym.workload.service.exception.WorkloadNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrainerWorkloadService {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadService.class);

    private final TrainerWorkloadDao trainerWorkloadDao;

    public TrainerWorkloadService(TrainerWorkloadDao trainerWorkloadDao) {
        this.trainerWorkloadDao = trainerWorkloadDao;
    }

    /**
     * Adds the duration of a training to its month, or subtracts it when the training was cancelled.
     * The summary never goes below zero. A trainer seen for the first time gets a new summary.
     */
    @Transactional
    public void update(WorkloadChange change) {
        TrainerWorkload trainer = trainerWorkloadDao.findByUsernameForUpdate(change.username())
                .orElseGet(() -> new TrainerWorkload(change.username()));
        trainer.setFirstName(change.firstName());
        trainer.setLastName(change.lastName());
        trainer.setActive(change.active());

        int year = change.trainingDate().getYear();
        int month = change.trainingDate().getMonthValue();
        YearWorkload yearWorkload = trainer.getYears().stream()
                .filter(y -> y.getYear() == year)
                .findFirst()
                .orElseGet(() -> addTo(trainer, new YearWorkload(year)));
        MonthWorkload monthWorkload = yearWorkload.getMonths().stream()
                .filter(m -> m.getMonth() == month)
                .findFirst()
                .orElseGet(() -> addTo(yearWorkload, new MonthWorkload(month, 0)));

        int delta = change.actionType() == ActionType.ADD ? change.trainingDuration() : -change.trainingDuration();
        monthWorkload.setDuration(Math.max(0, monthWorkload.getDuration() + delta));
        trainerWorkloadDao.save(trainer);
        log.info("Workload updated: trainer={}, action={}, year={}, month={}, duration={} min",
                change.username(), change.actionType(), year, month, monthWorkload.getDuration());
    }

    /**
     * Training summary duration of the month in minutes; 0 if the trainer has no trainings in this month.
     * @throws WorkloadNotFoundException if the trainer is unknown
     * @throws InvalidInputException if the month is not 1-12
     */
    @Transactional(readOnly = true)
    public int getMonthlyDuration(String username, int year, int month) {
        if (month < 1 || month > 12) {
            throw new InvalidInputException("month: must be between 1 and 12");
        }
        TrainerWorkload trainer = trainerWorkloadDao.findByUsername(username)
                .orElseThrow(() -> new WorkloadNotFoundException(username));
        int duration = trainer.getYears().stream()
                .filter(y -> y.getYear() == year)
                .flatMap(y -> y.getMonths().stream())
                .filter(m -> m.getMonth() == month)
                .mapToInt(MonthWorkload::getDuration)
                .sum();
        log.info("Workload found: trainer={}, year={}, month={}, duration={} min", username, year, month, duration);

        return duration;
    }

    private static YearWorkload addTo(TrainerWorkload trainer, YearWorkload year) {
        trainer.getYears().add(year);
        return year;
    }

    private static MonthWorkload addTo(YearWorkload year, MonthWorkload month) {
        year.getMonths().add(month);
        return month;
    }
}
