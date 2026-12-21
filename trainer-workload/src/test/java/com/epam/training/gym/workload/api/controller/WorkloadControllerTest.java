package com.epam.training.gym.workload.api.controller;

import com.epam.training.gym.workload.api.exception.GlobalExceptionHandler;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import com.epam.training.gym.workload.service.exception.InvalidInputException;
import com.epam.training.gym.workload.service.exception.WorkloadNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

    @ParameterizedTest
    @ValueSource(strings = {"0", "13"})
    void getReturnsBadRequestWhenServiceRejectsMonth(String month) throws Exception {
        when(service.getMonthlyDuration(eq("John.Smith"), eq(2026), anyInt()))
                .thenThrow(new InvalidInputException("month: must be between 1 and 12"));

        mockMvc.perform(get("/api/v1/workloads/John.Smith/2026/" + month))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("month: must be between 1 and 12"));

    }

    @Test
    void getRejectsYearThatIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/v1/workloads/John.Smith/abc/12"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' of parameter 'year'"));
    }

    @Test
    void unexpectedErrorIsInternalServerErrorWithoutDetails() throws Exception {
        when(service.getMonthlyDuration("John.Smith", 2026, 12)).thenThrow(new IllegalStateException("secret detail"));

        mockMvc.perform(get("/api/v1/workloads/John.Smith/2026/12"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"));
    }

    @Test
    void unsupportedMethodKeepsItsStatusAndAllowHeader() throws Exception {
        mockMvc.perform(delete("/api/v1/workloads"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405));
    }
}
