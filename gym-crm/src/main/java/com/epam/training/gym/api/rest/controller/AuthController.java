package com.epam.training.gym.api.rest.controller;

import com.epam.training.gym.api.facade.GymFacade;
import com.epam.training.gym.api.rest.ApiPaths;
import com.epam.training.gym.api.rest.auth.JwtService;
import com.epam.training.gym.api.rest.controller.api.AuthApiDocs;
import com.epam.training.gym.api.rest.dto.ChangePasswordRequest;
import com.epam.training.gym.api.rest.dto.LoginResponse;
import com.epam.training.gym.model.auth.Credentials;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/** Login and password change for a trainee or a trainer. Swagger docs: AuthApiDocs. */
@RestController
@RequestMapping(ApiPaths.LOGIN)
public class AuthController implements AuthApiDocs {

    private final GymFacade facade;
    private final JwtService jwtService;

    public AuthController(GymFacade facade, JwtService jwtService) {
        this.facade = facade;
        this.jwtService = jwtService;
    }

    /** Spring Security checks the username and password before this method: reaching it means success. */
    @Override
    @GetMapping
    public LoginResponse login(Principal principal) {
        return new LoginResponse(jwtService.createToken(principal.getName()));
    }

    @Override
    @PutMapping("/password")
    public void changePassword(Principal principal, @Valid @RequestBody ChangePasswordRequest request) {
        facade.changePassword(new Credentials(principal.getName(), request.oldPassword()), request.newPassword());
    }
}
