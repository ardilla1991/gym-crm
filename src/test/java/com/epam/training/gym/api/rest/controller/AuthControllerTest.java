package com.epam.training.gym.api.rest.controller;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.api.rest.TestPaths;
import com.epam.training.gym.api.rest.auth.CredentialsArgumentResolver;
import com.epam.training.gym.api.rest.auth.TestAuth;
import com.epam.training.gym.api.rest.exception.GlobalExceptionHandler;
import com.epam.training.gym.model.auth.Credentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class AuthControllerTest {

    private static final Credentials EMILY = new Credentials("Emily.Johnson", "secret");
    private static final String EMILY_HEADER = TestAuth.basic("Emily.Johnson", "secret");

    @Mock
    private GymFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(facade))
                .setCustomArgumentResolvers(new CredentialsArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_returnsOkWithoutCallingFacade() throws Exception {
        mockMvc.perform(get(TestPaths.LOGIN).header(HttpHeaders.AUTHORIZATION, EMILY_HEADER))
                .andExpect(status().isOk());

        verifyNoInteractions(facade);
    }

    @Test
    void changePassword_passesOldCredentialsAndNewPassword() throws Exception {
        mockMvc.perform(put(TestPaths.CHANGE_PASSWORD)
                        .header(HttpHeaders.AUTHORIZATION, EMILY_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newPassword": "newSecret1"}
                                """))
                .andExpect(status().isOk());

        verify(facade).changePassword(EMILY, "newSecret1");
    }

    @Test
    void changePassword_noAuthorizationHeader_doesNotCallFacade() throws Exception {
        mockMvc.perform(put(TestPaths.CHANGE_PASSWORD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newPassword": "newSecret1"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(facade);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "{\"newPassword\":null}", "{\"newPassword\":\"\"}",
            "{\"newPassword\":\"          \"}", "{\"newPassword\":\"336\"}",
            "{\"newPassword\":\"123456789\"}", "{\"newPassword\":\"12345678901\"}"
    })
    void changePassword_invalidNewPassword_returnsBadRequest(String body) throws Exception {
        mockMvc.perform(put(TestPaths.CHANGE_PASSWORD)
                        .header(HttpHeaders.AUTHORIZATION, EMILY_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facade);
    }

}
