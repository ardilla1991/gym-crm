package com.epam.training.gym.api.rest.controller;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.api.rest.TestPaths;
import com.epam.training.gym.api.rest.auth.JwtService;
import com.epam.training.gym.api.rest.dto.LoginResponse;
import com.epam.training.gym.api.rest.exception.GlobalExceptionHandler;
import com.epam.training.gym.model.auth.Credentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class AuthControllerTest {

    private static final String EMILY = "Emily.Johnson";
    private static final Principal EMILY_PRINCIPAL = () -> EMILY;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Mock
    private GymFacade facade;

    @Mock
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(facade, jwtService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_returnsTokenOfSignedInUser() throws Exception {
        when(jwtService.createToken(EMILY)).thenReturn("token-of-emily");

        String body = mockMvc.perform(get(TestPaths.LOGIN).principal(EMILY_PRINCIPAL))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals(new LoginResponse("token-of-emily"), JSON.readValue(body, LoginResponse.class));
        verifyNoInteractions(facade);
    }

    @Test
    void changePassword_passesOldPasswordFromBodyAndNewPassword() throws Exception {
        mockMvc.perform(put(TestPaths.CHANGE_PASSWORD)
                        .principal(EMILY_PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "oldSecret1", "newPassword": "newSecret1"}
                                """))
                .andExpect(status().isOk());

        verify(facade).changePassword(new Credentials(EMILY, "oldSecret1"), "newSecret1");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "{\"oldPassword\":\"oldSecret1\"}", "{\"oldPassword\":\"oldSecret1\",\"newPassword\":null}",
            "{\"oldPassword\":\"oldSecret1\",\"newPassword\":\"\"}",
            "{\"oldPassword\":\"oldSecret1\",\"newPassword\":\"          \"}",
            "{\"oldPassword\":\"oldSecret1\",\"newPassword\":\"336\"}",
            "{\"oldPassword\":\"oldSecret1\",\"newPassword\":\"123456789\"}",
            "{\"oldPassword\":\"oldSecret1\",\"newPassword\":\"12345678901\"}",
            "{\"newPassword\":\"newSecret1\"}", "{\"oldPassword\":\" \",\"newPassword\":\"newSecret1\"}"
    })
    void changePassword_invalidBody_returnsBadRequest(String body) throws Exception {
        mockMvc.perform(put(TestPaths.CHANGE_PASSWORD)
                        .principal(EMILY_PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facade);
    }

}
