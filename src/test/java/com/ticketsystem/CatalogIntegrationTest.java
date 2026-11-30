package com.ticketsystem;

import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogIntegrationTest extends ApiIntegrationTest {

    // --- Departments ----------------------------------------------------

    @Test
    void anyAuthenticatedUserCanListDepartments() throws Exception {
        createDepartment("RRHH");
        String token = employeeToken();

        mockMvc.perform(get("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].name").value("RRHH"))
                .andExpect(jsonPath("$.data[1].name").value("Soporte Técnico"));
    }

    @Test
    void nonManagerCannotCreateDepartment() throws Exception {
        String token = employeeToken();

        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"RRHH"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Solo el gerente puede gestionar departamentos."));
    }

    @Test
    void managerCanCreateAndShowDepartment() throws Exception {
        String token = managerToken();

        String body = mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"RRHH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Departamento creado."))
                .andExpect(jsonPath("$.data.name").value("RRHH"))
                .andExpect(jsonPath("$.data.created_at").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.data.id");

        mockMvc.perform(get("/api/v1/departments/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("RRHH"));
    }

    @Test
    void managerCanUpdateDepartmentWithPutAndPatch() throws Exception {
        String token = managerToken();

        mockMvc.perform(put("/api/v1/departments/" + department.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Soporte IT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Departamento actualizado."))
                .andExpect(jsonPath("$.data.name").value("Soporte IT"));

        mockMvc.perform(patch("/api/v1/departments/" + department.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mesa de Ayuda"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Mesa de Ayuda"));
    }

    @Test
    void managerCannotDeleteDepartmentWithUsers() throws Exception {
        String token = managerToken();

        mockMvc.perform(delete("/api/v1/departments/" + department.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message")
                        .value("El departamento tiene registros asociados y no puede eliminarse."));
    }

    @Test
    void managerCanDeleteEmptyDepartment() throws Exception {
        String token = managerToken();
        String body = mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Vacío"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.data.id");

        mockMvc.perform(delete("/api/v1/departments/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Departamento eliminado."))
                .andExpect(jsonPath("$.data").doesNotExist());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM departments WHERE id = ?", Integer.class, id.longValue())).isZero();
    }

    @Test
    void listingAndShowingUnknownDepartmentReturnNotFound() throws Exception {
        String token = employeeToken();

        mockMvc.perform(get("/api/v1/departments/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No encontrado."));

        mockMvc.perform(get("/api/v1/departments/not-a-number")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownDepartmentIsNotFoundBeforeTheRoleCheck() throws Exception {
        String token = employeeToken();

        mockMvc.perform(put("/api/v1/departments/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"RRHH"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/departments/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateDepartmentNameIsRejected() throws Exception {
        String token = managerToken();

        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Soporte Técnico"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El valor de nombre ya está en uso."))
                .andExpect(jsonPath("$.errors.name[0]").value("El valor de nombre ya está en uso."));
    }

    @Test
    void departmentNameIsRequiredAndLimitedTo255Characters() throws Exception {
        String token = managerToken();

        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El campo nombre es obligatorio."))
                .andExpect(jsonPath("$.errors.name[0]").value("El campo nombre es obligatorio."));

        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted("a".repeat(256))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.name[0]")
                        .value("El campo nombre no debe exceder los 255 caracteres."));
    }

    @Test
    void departmentNameIsTrimmedBeforeSaving() throws Exception {
        String token = managerToken();

        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  RRHH  "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("RRHH"));
    }

    // --- Categories -----------------------------------------------------

    @Test
    void managerCanCrudCategory() throws Exception {
        String token = managerToken();

        String body = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Redes"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Categoría creada."))
                .andExpect(jsonPath("$.data.name").value("Redes"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.data.id");

        mockMvc.perform(get("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Redes"));

        mockMvc.perform(put("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Networking"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Categoría actualizada."))
                .andExpect(jsonPath("$.data.name").value("Networking"));

        mockMvc.perform(delete("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Categoría eliminada."));

        mockMvc.perform(get("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatingACategoryWithItsOwnNameIsAllowed() throws Exception {
        String token = managerToken();
        String body = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Redes"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.data.id");

        mockMvc.perform(put("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Redes"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Redes"));
    }

    @Test
    void nonManagerCannotDeleteCategory() throws Exception {
        String managerToken = managerToken();
        String agentToken = token(Role.AGENT);
        Number id = createCategory(managerToken, "Redes");

        mockMvc.perform(delete("/api/v1/categories/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Solo el gerente puede gestionar categorías."));
    }

    @Test
    void managerCannotDeleteCategoryWithTickets() throws Exception {
        String token = managerToken();
        Number categoryId = createCategory(token, "Redes");
        User employee = createUser(Role.EMPLOYEE);
        insertTicket(employee, categoryId.longValue());

        mockMvc.perform(delete("/api/v1/categories/" + categoryId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message")
                        .value("El categoría tiene registros asociados y no puede eliminarse."));
    }

    @Test
    void duplicateAndInvalidCategoryNamesAreRejected() throws Exception {
        String token = managerToken();
        createCategory(token, "Redes");

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Redes"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.name[0]").value("El valor de nombre ya está en uso."));

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted("a".repeat(256))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.name[0]")
                        .value("El campo nombre no debe exceder los 255 caracteres."));
    }

    @Test
    void categoryEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/categories")).andExpect(status().isUnauthorized());
    }

    // --- Helpers --------------------------------------------------------

    private String employeeToken() throws Exception {
        return token(Role.EMPLOYEE);
    }

    private String managerToken() throws Exception {
        return token(Role.MANAGER);
    }

    private String token(Role role) throws Exception {
        return loginToken(createUser(role).email());
    }

    private Number createCategory(String token, String name) throws Exception {
        String body = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.data.id");
    }

    private void insertTicket(User creator, Long categoryId) {
        jdbcTemplate.update("""
                        INSERT INTO tickets (creator_id, department_id, category_id, subject,
                                             description, priority, status, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, now() AT TIME ZONE 'UTC', now() AT TIME ZONE 'UTC')
                        """,
                creator.id(),
                department.id(),
                categoryId,
                "Ticket de prueba",
                "Descripción de prueba",
                2,
                "waiting");
    }
}
