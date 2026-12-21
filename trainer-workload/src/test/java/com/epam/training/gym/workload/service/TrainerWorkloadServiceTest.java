package com.epam.training.gym.workload.service;

import com.epam.training.gym.workload.model.ActionType;
import com.epam.training.gym.workload.model.WorkloadChange;
import com.epam.training.gym.workload.service.exception.InvalidInputException;
import com.epam.training.gym.workload.service.exception.WorkloadNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class TrainerWorkloadServiceTest {

    private static final String USERNAME = "John.Smith";

    @Autowired
    private TrainerWorkloadService service;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean() {
        jdbcTemplate.execute("DELETE FROM month_workload");
        jdbcTemplate.execute("DELETE FROM year_workload");
        jdbcTemplate.execute("DELETE FROM trainer_workload");
    }

    @Test
    void addSumsDurationsOfTheSameMonth() {
        service.update(request(LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 12, 20), 45, ActionType.ADD));

        assertEquals(105, service.getMonthlyDuration(USERNAME, 2026, 12));
    }

    @Test
    void monthsAndYearsAreSeparate() {
        service.update(request(LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 11, 3), 30, ActionType.ADD));
        service.update(request(LocalDate.of(2027, 12, 3), 90, ActionType.ADD));

        assertEquals(60, service.getMonthlyDuration(USERNAME, 2026, 12));
        assertEquals(30, service.getMonthlyDuration(USERNAME, 2026, 11));
        assertEquals(90, service.getMonthlyDuration(USERNAME, 2027, 12));
        assertEquals(0, service.getMonthlyDuration(USERNAME, 2026, 1));
    }


    @Test
    void parallelUpdatesOfOneTrainerAreNotLost() throws Exception {
        // The trainer exists before the threads start: the lock protects an existing row
        service.update(request(LocalDate.of(2026, 12, 3), 1, ActionType.ADD));
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<?>> calls = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                calls.add(pool.submit(() -> service.update(request(LocalDate.of(2026, 12, 3), 1, ActionType.ADD))));
            }
            for (Future<?> call : calls) {
                call.get();
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(41, service.getMonthlyDuration(USERNAME, 2026, 12));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 13})
    void monthOutOfRangeIsRejected(int month) {
        assertThrows(InvalidInputException.class, () -> service.getMonthlyDuration(USERNAME, 2026, month));
    }
    @Test
    void deleteSubtractsDuration() {
        service.update(request(LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 12, 3), 25, ActionType.DELETE));

        assertEquals(35, service.getMonthlyDuration(USERNAME, 2026, 12));
    }

    @Test
    void deleteNeverGoesBelowZero() {
        service.update(request(LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 12, 3), 100, ActionType.DELETE));

        assertEquals(0, service.getMonthlyDuration(USERNAME, 2026, 12));
    }

    @Test
    void trainerDataIsUpdatedWithEveryRequest() {
        service.update(request(LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
        service.update(new WorkloadChange(USERNAME, "Jane", "Doe", false, LocalDate.of(2026, 12, 4), 10,
                ActionType.ADD));

        Map<String, Object> trainer = jdbcTemplate.queryForMap("SELECT * FROM trainer_workload WHERE username = ?", USERNAME);
        assertEquals("Jane", trainer.get("first_name"));
        assertEquals("Doe", trainer.get("last_name"));
        assertEquals(false, trainer.get("active"));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM trainer_workload", Integer.class));
    }

    @Test
    void unknownTrainerIsNotFound() {
        assertThrows(WorkloadNotFoundException.class, () -> service.getMonthlyDuration("No.Body", 2026, 12));
    }

    private static WorkloadChange request(LocalDate date, int duration, ActionType action) {
        return new WorkloadChange(USERNAME, "John", "Smith", true, date, duration, action);
    }
}
