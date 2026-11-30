package com.ticketsystem.application.service;

import com.ticketsystem.domain.exception.UnauthenticatedException;
import com.ticketsystem.domain.exception.ValidationFailureException;
import com.ticketsystem.domain.model.IssuedToken;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.TokenClaims;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.AuthResult;
import com.ticketsystem.domain.port.in.AuthUseCase;
import com.ticketsystem.domain.port.in.RegisterCommand;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.PasswordHasher;
import com.ticketsystem.domain.port.out.RevokedTokenRepository;
import com.ticketsystem.domain.port.out.TokenService;
import com.ticketsystem.domain.port.out.UserRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Caso de uso de autenticación. Implementa exactamente las reglas del
 * AuthService de Laravel: registro con rol por defecto employee, login con
 * mensaje de credenciales inválidas, logout con blacklist y refresh que emite
 * un token nuevo.
 */
public class AuthService implements AuthUseCase {

    static final String INVALID_CREDENTIALS = "Las credenciales no son válidas.";

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;
    private final RevokedTokenRepository revokedTokenRepository;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            PasswordHasher passwordHasher,
            TokenService tokenService,
            RevokedTokenRepository revokedTokenRepository,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
        this.revokedTokenRepository = revokedTokenRepository;
        this.clock = clock;
    }

    @Override
    public AuthResult register(RegisterCommand command) {
        if (userRepository.existsByEmail(command.email())) {
            throw ValidationFailureException.of("email", "El valor de correo electrónico ya está en uso.");
        }
        if (!departmentRepository.existsById(command.departmentId())) {
            throw ValidationFailureException.of("department_id", "El valor seleccionado para departamento es inválido.");
        }

        // Las columnas son TIMESTAMP(0): se trunca para que la respuesta
        // coincida con lo que realmente guarda la base de datos.
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Role role = command.role() == null ? Role.EMPLOYEE : command.role();
        User user = new User(
                null,
                command.name(),
                command.email(),
                passwordHasher.hash(command.password()),
                role,
                command.departmentId(),
                null,
                now,
                now
        );

        User saved = userRepository.save(user);
        IssuedToken token = tokenService.issue(saved);
        return new AuthResult(saved, token.token());
    }

    @Override
    public AuthResult login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .filter(candidate -> passwordHasher.matches(password, candidate.passwordHash()))
                .orElseThrow(() -> ValidationFailureException.of("email", INVALID_CREDENTIALS));

        IssuedToken token = tokenService.issue(user);
        return new AuthResult(user, token.token());
    }

    @Override
    public User currentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);
    }

    @Override
    public void logout(String token) {
        tokenService.parse(token).ifPresent(this::revoke);
    }

    @Override
    public String refresh(String token) {
        TokenClaims claims = tokenService.parse(token)
                .orElseThrow(UnauthenticatedException::new);

        revoke(claims);

        User user = userRepository.findById(claims.userId())
                .orElseThrow(UnauthenticatedException::new);
        return tokenService.issue(user).token();
    }

    private void revoke(TokenClaims claims) {
        revokedTokenRepository.revoke(claims.jti(), claims.expiresAt());
    }
}
