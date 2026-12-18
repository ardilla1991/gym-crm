package com.epam.training.gym.service;

import com.epam.training.gym.model.Trainee;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.criteria.TraineeTrainingCriteria;

import java.util.List;

public interface TraineeService extends AccountService<Trainee> {
    /**
     * Creates a trainee profile with a generated username and password.
     * @return the saved trainee; its user holds the generated username and password
     * @throws jakarta.validation.ConstraintViolationException if a required field is missing
     */
    Trainee create(Trainee trainee);

    /**
     * Updates first name, last name, active status, date of birth and address.
     * Username and password are not changed here.
     * @return the updated trainee with the trainers list loaded
     * @throws com.epam.training.gym.service.exception.EntityNotFoundException if the user is not a trainee
     * @throws jakarta.validation.ConstraintViolationException if a required field is missing
     */
    Trainee update(String username, Trainee newData);

    /** Hard delete; the trainee's trainings are deleted too. */
    void delete(String username);

    /** The trainee's trainings; null criteria means no filters. */
    List<Training> getTrainings(String username, TraineeTrainingCriteria criteria);

    /**
     * Active trainers that are not in the trainee's trainers list.
     * @throws com.epam.training.gym.service.exception.EntityNotFoundException if the user is not a trainee
     */
    List<Trainer> getUnassignedTrainers(String username);

    /**
     * Replaces the trainee's trainers list.
     * @return the trainers now assigned to the trainee
     * @throws com.epam.training.gym.service.exception.EntityNotFoundException if any username is unknown;
     *         the list is not changed then
     * @throws com.epam.training.gym.service.exception.InvalidInputException
     *         if the list is null or empty, or has blank or repeated usernames
     */
    List<Trainer> updateTrainers(String username, List<String> trainerUsernames);
}
