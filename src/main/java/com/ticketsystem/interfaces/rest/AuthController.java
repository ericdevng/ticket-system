package com.ticketsystem.interfaces.rest;

import com.ticketsystem.domain.exception.UnauthenticatedException;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.AuthResult;
import com.ticketsystem.domain.port.in.AuthUseCase;
import com.ticketsystem.domain.port.in.RegisterCommand;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import com.ticketsystem.interfaces.rest.dto.AuthResponse;
import com.ticketsystem.interfaces.rest.dto.LoginRequest;
import com.ticketsystem.interfaces.rest.dto.RegisterRequest;
import com.ticketsystem.interfaces.rest.dto.TokenResponse;
import com.ticketsystem.interfaces.rest.dto.UserResponse;
import com.ticketsystem.interfaces.rest.validation.AuthRequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthUseCase authUseCase;
    private final AuthRequestValidator requestValidator;

    public AuthController(AuthUseCase authUseCase, AuthRequestValidator requestValidator) {
        this.authUseCase = authUseCase;
        this.requestValidator = requestValidator;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiSuccessResponse<AuthResponse>> register(@RequestBody RegisterRequest request) {
        RegisterCommand command = requestValidator.validateRegister(request);
        AuthResult result = authUseCase.register(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiSuccessResponse.ok("Usuario registrado.", AuthResponse.from(result)));
    }

    @PostMapping("/login")
    public ApiSuccessResponse<AuthResponse> login(@RequestBody LoginRequest request) {
        requestValidator.validateLogin(request);
        AuthResult result = authUseCase.login(request.email().trim(), request.password());
        return ApiSuccessResponse.ok("Sesión iniciada.", AuthResponse.from(result));
    }

    @GetMapping("/me")
    public ApiSuccessResponse<UserResponse> me(@AuthenticationPrincipal User authenticatedUser) {
        User user = authUseCase.currentUser(authenticatedUser.id());
        return ApiSuccessResponse.ok(UserResponse.from(user));
    }

    @PostMapping("/logout")
    public ApiSuccessResponse<Void> logout(HttpServletRequest request) {
        authUseCase.logout(bearerToken(request));
        return ApiSuccessResponse.ok("Sesión cerrada.", null);
    }

    @PostMapping("/refresh")
    public ApiSuccessResponse<TokenResponse> refresh(HttpServletRequest request) {
        String token = authUseCase.refresh(bearerToken(request));
        return ApiSuccessResponse.ok("Token renovado.", new TokenResponse(token));
    }

    private String bearerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length()).trim();
        }
        throw new UnauthenticatedException();
    }
}
