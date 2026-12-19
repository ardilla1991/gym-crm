package com.epam.training.gym.workload.api.controller;

import com.epam.training.gym.workload.api.exception.GlobalExceptionHandler;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import com.epam.training.gym.workload.service.exception.WorkloadNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkloadControllerTest {

    private static final String VALID_BODY = """
            {"username":"John.Smith","firstName":"John","lastName":"Smith","isActive":true,
             "trainingDate":"2026-12-03","trainingDuration":60,"actionType":"ADD"}""";

    private TrainerWorkloadService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(TrainerWorkloadService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new WorkloadController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void updateReturnsOk() throws Exception {
        mockMvc.perform(post("/api/v1/workloads").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());

        verify(service).update(any());
    }

    @Test
    void updateRejectsInvalidBody() throws Exception {
        String body = VALID_BODY.replace("\"trainingDuration\":60", "\"trainingDuration\":0");

        mockMvc.perform(post("/api/v1/workloads").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("trainingDuration: must be greater than 0"));

        verify(service, never()).update(any());
    }

    @Test
    void updateRejectsUnknownActionType() throws Exception {
        String body = VALID_BODY.replace("ADD", "MOVE");

        mockMvc.perform(post("/api/v1/workloads").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getReturnsMonthlyDuration() throws Exception {
        when(service.getMonthlyDuration("John.Smith", 2026, 12)).thenReturn(105);

        mockMvc.perform(get("/api/v1/workloads/John.Smith/2026/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("John.Smith"))
                .andExpect(jsonPath("$.duration").value(105));
    }

    @Test
    void getReturnsNotFoundForUnknownTrainer() throws Exception {
        when(service.getMonthlyDuration("No.Body", 2026, 12)).thenThrow(new WorkloadNotFoundException("No.Body"));

        mockMvc.perform(get("/api/v1/workloads/No.Body/2026/12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
