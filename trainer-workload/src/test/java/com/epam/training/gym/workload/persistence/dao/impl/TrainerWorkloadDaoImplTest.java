package com.epam.training.gym.workload.persistence.dao.impl;

import com.epam.training.gym.workload.model.MonthWorkload;
import com.epam.training.gym.workload.model.TrainerWorkload;
import com.epam.training.gym.workload.model.YearWorkload;
import com.epam.training.gym.workload.persistence.dao.TrainerWorkloadDao;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every test runs in a transaction that is rolled back; flush and clear make the DAO read from the database. */
@SpringBootTest
@Transactional
class TrainerWorkloadDaoImplTest {

    private static final String USERNAME = "John.Smith";

    @Autowired
    private TrainerWorkloadDao dao;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findByUsername_unknownTrainer_isEmpty() {
        assertTrue(dao.findByUsername("No.Body").isEmpty());
    }

    @Test
    void save_newTrainer_isFoundWithItsMonths() {
        dao.save(trainerWithMonth(12, 60));
        reloadFromDatabase();

        TrainerWorkload found = dao.findByUsername(USERNAME).orElseThrow();

        assertEquals("John", found.getFirstName());
        assertEquals(2026, found.getYears().get(0).getYear());
        assertEquals(60, found.getYears().get(0).getMonths().get(0).getDuration());
    }

    @Test
    void save_existingTrainer_updatesMonthAndAddsNewOne() {
        dao.save(trainerWithMonth(12, 60));
        reloadFromDatabase();
        TrainerWorkload loaded = dao.findByUsername(USERNAME).orElseThrow();
        loaded.getYears().get(0).getMonths().get(0).setDuration(25);
        loaded.getYears().get(0).getMonths().add(new MonthWorkload(11, 30));

        dao.save(loaded);
        reloadFromDatabase();

        YearWorkload year = dao.findByUsername(USERNAME).orElseThrow().getYears().get(0);
        assertEquals(2, year.getMonths().size());
        assertEquals(30, year.getMonths().get(0).getDuration());
        assertEquals(25, year.getMonths().get(1).getDuration());
    }

    @Test
    void findByUsernameForUpdate_returnsTheSameTrainerAsFindByUsername() {
        dao.save(trainerWithMonth(12, 60));
        reloadFromDatabase();

        TrainerWorkload locked = dao.findByUsernameForUpdate(USERNAME).orElseThrow();

        assertEquals(60, locked.getYears().get(0).getMonths().get(0).getDuration());
        assertTrue(dao.findByUsernameForUpdate("No.Body").isEmpty());
    }

    private static TrainerWorkload trainerWithMonth(int month, int duration) {
        TrainerWorkload trainer = new TrainerWorkload(USERNAME);
        trainer.setFirstName("John");
        trainer.setLastName("Smith");
        trainer.setActive(true);
        YearWorkload year = new YearWorkload(2026);
        year.getMonths().add(new MonthWorkload(month, duration));
        trainer.getYears().add(year);
        return trainer;
    }

    private void reloadFromDatabase() {
        entityManager.flush();
        entityManager.clear();
    }
}
