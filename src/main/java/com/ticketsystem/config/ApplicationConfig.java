package com.ticketsystem.config;

import com.ticketsystem.application.service.AuthService;
import com.ticketsystem.application.service.CategoryService;
import com.ticketsystem.application.service.DepartmentService;
import com.ticketsystem.application.service.TicketService;
import com.ticketsystem.application.service.UserService;
import com.ticketsystem.domain.port.in.AuthUseCase;
import com.ticketsystem.domain.port.in.CategoryUseCase;
import com.ticketsystem.domain.port.in.DepartmentUseCase;
import com.ticketsystem.domain.port.in.TicketUseCase;
import com.ticketsystem.domain.port.in.UserUseCase;
import com.ticketsystem.domain.port.out.CategoryRepository;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.NotificationRepository;
import com.ticketsystem.domain.port.out.PasswordHasher;
import com.ticketsystem.domain.port.out.RevokedTokenRepository;
import com.ticketsystem.domain.port.out.TicketHistoryRepository;
import com.ticketsystem.domain.port.out.TicketRepository;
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
    public DepartmentUseCase departmentUseCase(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        return new DepartmentService(departmentRepository, userRepository, clock);
    }

    @Bean
    public CategoryUseCase categoryUseCase(CategoryRepository categoryRepository, Clock clock) {
        return new CategoryService(categoryRepository, clock);
    }

    @Bean
    public TicketUseCase ticketUseCase(
            TicketRepository ticketRepository,
            TicketHistoryRepository ticketHistoryRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        return new TicketService(
                ticketRepository,
                ticketHistoryRepository,
                notificationRepository,
                userRepository,
                clock
        );
    }

    @Bean
    public UserUseCase userUseCase(UserRepository userRepository) {
        return new UserService(userRepository);
    }
}
