package com.ticketsystem;

import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends ApiIntegrationTest {

    @Test
    void protectedEndpointsRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/departments")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerCreatesUserAndReturnsToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nuevo Empleado",
                                  "email": "nuevo@example.com",
                                  "password": "secret1234",
                                  "password_confirmation": "secret1234",
                                  "department_id": %d
                                }
                                """.formatted(department.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Usuario registrado."))
                .andExpect(jsonPath("$.data.user.email").value("nuevo@example.com"))
                .andExpect(jsonPath("$.data.user.role").value("employee"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        assertThat(userRepository.findByEmail("nuevo@example.com")).isPresent();

        // Los timestamps deben hacer round-trip sin desplazamiento de zona
        // horaria: lo que devuelve el registro es lo que devuelve /auth/me.
        String body = result.getResponse().getContentAsString();
        String createdAt = com.jayway.jsonpath.JsonPath.read(body, "$.data.user.created_at");
        String token = com.jayway.jsonpath.JsonPath.read(body, "$.data.token");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created_at").value(createdAt))
                .andExpect(jsonPath("$.data.updated_at").value(createdAt));
    }

    @Test
    void registerAcceptsExplicitRole() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nuevo Agente",
                                  "email": "agente-nuevo@example.com",
                                  "password": "secret1234",
                                  "password_confirmation": "secret1234",
                                  "role": "agent",
                                  "department_id": %d
                                }
                                """.formatted(department.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("agent"));
    }

    @Test
    void registerRejectsInvalidDepartment() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nuevo Empleado",
                                  "email": "nuevo@example.com",
                                  "password": "secret1234",
                                  "password_confirmation": "secret1234",
                                  "department_id": 9999
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El valor seleccionado para departamento es inválido."))
                .andExpect(jsonPath("$.errors.department_id[0]").value("El valor seleccionado para departamento es inválido."));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        User existing = createUser(Role.EMPLOYEE);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nuevo Empleado",
                                  "email": "%s",
                                  "password": "secret1234",
                                  "password_confirmation": "secret1234",
                                  "department_id": %d
                                }
                                """.formatted(existing.email(), department.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El valor de correo electrónico ya está en uso."))
                .andExpect(jsonPath("$.errors.email[0]").value("El valor de correo electrónico ya está en uso."));
    }

    @Test
    void registerValidatesPasswordConfirmation() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nuevo Empleado",
                                  "email": "nuevo@example.com",
                                  "password": "secret1234",
                                  "password_confirmation": "otra-clave",
                                  "department_id": %d
                                }
                                """.formatted(department.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.password[0]").value("La confirmación de contraseña no coincide."));
    }

    @Test
    void loginReturnsUserDataAndToken() throws Exception {
        User user = createUser(Role.EMPLOYEE);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"password"}
                                """.formatted(user.email())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Sesión iniciada."))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value(user.email()));
    }

    @Test
    void loginRejectsInvalidCredentials() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@example.com","password":"wrong-password"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Las credenciales no son válidas."))
                .andExpect(jsonPath("$.errors.email[0]").value("Las credenciales no son válidas."));
    }

    @Test
    void meReturnsTheAuthenticatedUser() throws Exception {
        User user = createUser(Role.EMPLOYEE);
        String token = loginToken(user.email());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(user.id()))
                .andExpect(jsonPath("$.data.email").value(user.email()));
    }

    @Test
    void logoutInvalidatesTheToken() throws Exception {
        User user = createUser(Role.EMPLOYEE);
        String token = loginToken(user.email());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Sesión cerrada."));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthenticated."));
    }

    @Test
    void refreshReturnsANewTokenAndInvalidatesTheOldOne() throws Exception {
        User user = createUser(Role.EMPLOYEE);
        String token = loginToken(user.email());

        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Token renovado."))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String newToken = com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.data.token");
        assertThat(newToken).isNotEqualTo(token);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(user.id()));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
