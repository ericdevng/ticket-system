package com.ticketsystem;

import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.out.CategoryRepository;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.PasswordHasher;
import com.ticketsystem.domain.port.out.TicketRepository;
import com.ticketsystem.domain.port.out.UserRepository;
import com.ticketsystem.interfaces.rest.dto.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base para tests de API: base de datos PostgreSQL de test, limpieza entre
 * tests y helpers para crear usuarios/autenticarse.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected DepartmentRepository departmentRepository;

    @Autowired
    protected CategoryRepository categoryRepository;

    @Autowired
    protected TicketRepository ticketRepository;

    @Autowired
    protected PasswordHasher passwordHasher;

    protected Department department;

    @BeforeEach
    void resetDatabase() {
        jdbcTemplate.execute("""
                TRUNCATE TABLE revoked_tokens, notifications, agent_change_requests,
                    ticket_history, comments, tickets, users, categories, departments
                RESTART IDENTITY CASCADE
                """);
        Instant now = Instant.now();
        department = departmentRepository.save(new Department(null, "Soporte Técnico", now, now));
    }

    protected Department createDepartment(String name) {
        Instant now = Instant.now();
        return departmentRepository.save(new Department(null, name, now, now));
    }

    protected User createUser(Role role) {
        return createUser(role, "Test User", "user-" + UUID.randomUUID() + "@example.com");
    }

    protected User createUser(Role role, String email) {
        return createUser(role, "Test User", email);
    }

    protected User createUser(Role role, String name, String email) {
        Instant now = Instant.now();
        return userRepository.save(new User(
                null,
                name,
                email,
                passwordHasher.hash("password"),
                role,
                department.id(),
                null,
                now,
                now
        ));
    }

    protected Category createCategory(String name) {
        Instant now = Instant.now();
        return categoryRepository.save(new Category(null, name, now, now));
    }

    protected Ticket createTicket(
            User creator,
            Category category,
            TicketStatus status,
            Long assignedAgentId
    ) {
        Instant now = Instant.now();
        return ticketRepository.save(new Ticket(
                null,
                creator.id(),
                department.id(),
                category.id(),
                assignedAgentId,
                "Ticket de prueba",
                "Descripción de prueba",
                Ticket.PRIORITY_LOW,
                status,
                null,
                null,
                null,
                now,
                now
        ));
    }

    protected String loginToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"password"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();

        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    protected LoginRequest loginRequest(String email) {
        return new LoginRequest(email, "password");
    }
}
