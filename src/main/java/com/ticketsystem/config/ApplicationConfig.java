package com.ticketsystem.config;

import com.ticketsystem.application.service.AuthService;
import com.ticketsystem.application.service.DepartmentService;
import com.ticketsystem.domain.port.in.AuthUseCase;
import com.ticketsystem.domain.port.in.DepartmentQueryUseCase;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.PasswordHasher;
import com.ticketsystem.domain.port.out.RevokedTokenRepository;
import com.ticketsystem.domain.port.out.TokenService;
import com.ticketsystem.domain.port.out.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ApplicationConfig {

    @Bean
    public AuthUseCase authUseCase(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            PasswordHasher passwordHasher,
            TokenService tokenService,
            RevokedTokenRepository revokedTokenRepository,
            Clock clock
    ) {
        return new AuthService(
                userRepository,
                departmentRepository,
                passwordHasher,
                tokenService,
                revokedTokenRepository,
                clock
        );
    }

    @Bean
    public DepartmentQueryUseCase departmentQueryUseCase(DepartmentRepository departmentRepository) {
        return new DepartmentService(departmentRepository);
    }
}
