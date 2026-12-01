package com.ticketsystem;

import com.jayway.jsonpath.JsonPath;
import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TicketIntegrationTest extends ApiIntegrationTest {

    private static final String MANAGER_ONLY = "Solo el gerente puede realizar esta acción.";

    // --- Flujo completo -------------------------------------------------

    @Test
    void fullFlowMatchesLegacy() throws Exception {
        User manager = createUser(Role.MANAGER);
        User agent = createUser(Role.AGENT);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");

        String employeeToken = token(employee);
        String managerToken = token(manager);
        String agentToken = token(agent);

        String created = mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": %d,
                                  "category_id": %d,
                                  "subject": "No enciende mi PC",
                                  "description": "Detalle del problema.",
                                  "priority": 3
                                }
                                """.formatted(department.id(), category.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Ticket creado."))
                .andExpect(jsonPath("$.data.status").value("waiting"))
                .andExpect(jsonPath("$.data.priority").value(3))
                .andExpect(jsonPath("$.data.creator.id").value(employee.id()))
                .andExpect(jsonPath("$.data.department.id").value(department.id()))
                .andExpect(jsonPath("$.data.category.id").value(category.id()))
                .andExpect(jsonPath("$.data.assigned_agent").value((Object) null))
                .andExpect(jsonPath("$.data.comments_count").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long ticketId = id(created);

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(agent.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Asignación actualizada."))
                .andExpect(jsonPath("$.data.status").value("in_progress"))
                .andExpect(jsonPath("$.data.assigned_agent.id").value(agent.id()));

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Ticket aceptado."))
                .andExpect(jsonPath("$.data.status").value("in_progress"));

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "finished"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Estado actualizado."))
                .andExpect(jsonPath("$.data.status").value("finished"))
                .andExpect(jsonPath("$.data.finished_at").isNotEmpty());

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Resolución confirmada."))
                .andExpect(jsonPath("$.data.confirmed_at").isNotEmpty());

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Ticket cerrado."))
                .andExpect(jsonPath("$.data.status").value("closed"))
                .andExpect(jsonPath("$.data.closed_at").isNotEmpty());

        assertThat(jdbcTemplate.queryForList(
                "SELECT action FROM ticket_history WHERE ticket_id = ? ORDER BY id",
                String.class, ticketId))
                .containsExactly(
                        "created",
                        "status_changed",
                        "assigned",
                        "status_changed",
                        "confirmed_resolved",
                        "closed"
                );
    }

    // --- Visibilidad ----------------------------------------------------

    @Test
    void employeeOnlySeesOwnTickets() throws Exception {
        User employee = createUser(Role.EMPLOYEE);
        User other = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        long ticketId = createTicket(other, category, TicketStatus.WAITING, null).id();

        mockMvc.perform(get("/api/v1/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("No encontrado."));

        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0))
                .andExpect(jsonPath("$.meta.total").value(0))
                .andExpect(jsonPath("$.meta.current_page").value(1))
                .andExpect(jsonPath("$.meta.last_page").value(1));
    }

    @Test
    void agentSeesOwnAndAssignedTickets() throws Exception {
        User agent = createUser(Role.AGENT);
        Category category = createCategory("Hardware");
        createTicket(createUser(Role.EMPLOYEE), category, TicketStatus.WAITING, agent.id());
        createTicket(createUser(Role.EMPLOYEE), category, TicketStatus.WAITING, null);
        createTicket(agent, category, TicketStatus.WAITING, null);

        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(agent))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void managerSeesAllTickets() throws Exception {
        User manager = createUser(Role.MANAGER);
        Category category = createCategory("Hardware");
        createTicket(createUser(Role.EMPLOYEE), category, TicketStatus.WAITING, null);
        createTicket(createUser(Role.EMPLOYEE), category, TicketStatus.WAITING, null);

        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    // --- Filtros y paginación ------------------------------------------

    @Test
    void filtersAndSearchMatchLegacy() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        User agent = createUser(Role.AGENT);
        Category red = createCategory("Redes");
        Category hardware = createCategory("Hardware");
        String token = token(manager);

        long first = createTicket(employee, red, TicketStatus.WAITING, null).id();
        long second = createTicket(employee, hardware, TicketStatus.IN_PROGRESS, agent.id()).id();
        jdbcTemplate.update("UPDATE tickets SET subject = ?, priority = ? WHERE id = ?", "Problema de red", 3, first);
        jdbcTemplate.update("UPDATE tickets SET subject = ?, priority = ? WHERE id = ?", "Problema de impresora", 2, second);

        mockMvc.perform(get("/api/v1/tickets?search=RED")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(first));

        mockMvc.perform(get("/api/v1/tickets?status=in_progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(second));

        mockMvc.perform(get("/api/v1/tickets?priority=3")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(first));

        mockMvc.perform(get("/api/v1/tickets?category_id=" + red.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(first));

        mockMvc.perform(get("/api/v1/tickets?assigned_agent_id=" + agent.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(second));

        mockMvc.perform(get("/api/v1/tickets?department_id=" + department.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Un estado desconocido no es un error: simplemente no devuelve nada.
        mockMvc.perform(get("/api/v1/tickets?status=unknown")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/tickets?per_page=1&page=2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.meta.current_page").value(2))
                .andExpect(jsonPath("$.meta.last_page").value(2))
                .andExpect(jsonPath("$.meta.per_page").value(1))
                .andExpect(jsonPath("$.meta.total").value(2));
    }

    @Test
    void defaultPageSizeIsFifteen() throws Exception {
        User manager = createUser(Role.MANAGER);
        Category category = createCategory("Hardware");
        User employee = createUser(Role.EMPLOYEE);
        for (int index = 0; index < 16; index++) {
            createTicket(employee, category, TicketStatus.WAITING, null);
        }

        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(15))
                .andExpect(jsonPath("$.meta.per_page").value(15))
                .andExpect(jsonPath("$.meta.total").value(16))
                .andExpect(jsonPath("$.meta.last_page").value(2));
    }

    // --- Edición --------------------------------------------------------

    @Test
    void onlyManagerCanEditAndChangesAreTraced() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        User agent = createUser(Role.AGENT);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, agent.id());

        String payload = """
                {"priority": 4}
                """;

        mockMvc.perform(put("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(MANAGER_ONLY));

        mockMvc.perform(put("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Ticket actualizado."))
                .andExpect(jsonPath("$.data.priority").value(4));

        List<Map<String, Object>> history = jdbcTemplate.queryForList(
                "SELECT action, old_value, new_value FROM ticket_history WHERE ticket_id = ?",
                ticket.id());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).get("action")).isEqualTo("field_changed:priority");
        assertThat(history.get(0).get("old_value")).isEqualTo("1");
        assertThat(history.get(0).get("new_value")).isEqualTo("4");
    }

    @Test
    void updatingWithoutChangesDoesNotCreateHistory() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, null);

        mockMvc.perform(put("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(ticket.id()));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ticket_history WHERE ticket_id = ?",
                Integer.class, ticket.id())).isZero();
    }

    // --- Asignación -----------------------------------------------------

    @Test
    void assignmentRulesMatchLegacy() throws Exception {
        User manager = createUser(Role.MANAGER);
        User agent = createUser(Role.AGENT);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, null);
        String managerToken = token(manager);

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(manager.id())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(MANAGER_ONLY));

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(employee.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El ticket solo puede asignarse a un agente."));

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": 999999}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El valor seleccionado para agente asignado es inválido."));

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": "%s"}
                                """.formatted("abc")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.assigned_agent_id[0]")
                        .value("El campo agente asignado debe ser un número entero."));

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(agent.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("in_progress"))
                .andExpect(jsonPath("$.data.assigned_agent.id").value(agent.id()));

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("waiting"))
                .andExpect(jsonPath("$.data.assigned_agent").value((Object) null));

        Ticket finished = createTicket(employee, category, TicketStatus.FINISHED, agent.id());
        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(agent.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Un ticket terminado o cerrado no puede reasignarse."));
    }

    @Test
    void managerCanAssignHimselfWithoutNotification() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, null);

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(manager.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assigned_agent.id").value(manager.id()))
                .andExpect(jsonPath("$.data.status").value("in_progress"));

        assertThat(notifications(manager.id())).isEmpty();
    }

    // --- Aceptación y estados ------------------------------------------

    @Test
    void acceptRulesMatchLegacy() throws Exception {
        User agent = createUser(Role.AGENT);
        User otherAgent = createUser(Role.AGENT);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket waiting = createTicket(employee, category, TicketStatus.WAITING, agent.id());

        mockMvc.perform(post("/api/v1/tickets/" + waiting.id() + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(otherAgent))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Este ticket no te pertenece."));

        mockMvc.perform(post("/api/v1/tickets/" + waiting.id() + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(agent))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("in_progress"));

        assertThat(jdbcTemplate.queryForList(
                "SELECT action FROM ticket_history WHERE ticket_id = ?",
                String.class, waiting.id()))
                .containsExactly("accepted");

        Ticket finished = createTicket(employee, category, TicketStatus.FINISHED, agent.id());
        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/accept")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(agent))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Este ticket ya no puede aceptarse."));
    }

    @Test
    void agentTransitionRulesMatchLegacy() throws Exception {
        User agent = createUser(Role.AGENT);
        User otherAgent = createUser(Role.AGENT);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        String agentToken = token(agent);

        Ticket waiting = createTicket(employee, category, TicketStatus.WAITING, agent.id());
        mockMvc.perform(post("/api/v1/tickets/" + waiting.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "finished"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("finished"))
                .andExpect(jsonPath("$.data.finished_at").isNotEmpty());

        Ticket inProgress = createTicket(employee, category, TicketStatus.IN_PROGRESS, agent.id());
        mockMvc.perform(post("/api/v1/tickets/" + inProgress.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "waiting"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("No puedes pasar el ticket de in_progress a waiting."));

        Ticket other = createTicket(employee, category, TicketStatus.IN_PROGRESS, otherAgent.id());
        mockMvc.perform(post("/api/v1/tickets/" + other.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "finished"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No puedes cambiar el estado de este ticket."));

        mockMvc.perform(post("/api/v1/tickets/" + other.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "finished"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No puedes cambiar el estado de este ticket."));

        mockMvc.perform(post("/api/v1/tickets/" + inProgress.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "closed"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El cierre debe realizarse con la confirmación del creador."));

        mockMvc.perform(post("/api/v1/tickets/" + inProgress.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "invalid"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El valor seleccionado para estado es inválido."))
                .andExpect(jsonPath("$.errors.status[0]")
                        .value("El valor seleccionado para estado es inválido."));
    }

    @Test
    void managerHasFullTransitionFlexibilityAndSameStatusIsANoop() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.FINISHED, null);
        String managerToken = token(manager);

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "waiting"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("waiting"))
                .andExpect(jsonPath("$.data.finished_at").value((Object) null));

        int historyBefore = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ticket_history WHERE ticket_id = ?", Integer.class, ticket.id());

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "waiting"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("waiting"));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ticket_history WHERE ticket_id = ?",
                Integer.class, ticket.id())).isEqualTo(historyBefore);
    }

    // --- Confirmación, cierre y reapertura -----------------------------

    @Test
    void confirmationRulesMatchLegacy() throws Exception {
        User employee = createUser(Role.EMPLOYEE);
        User agent = createUser(Role.AGENT);
        User manager = createUser(Role.MANAGER);
        Category category = createCategory("Hardware");

        Ticket waiting = createTicket(employee, category, TicketStatus.WAITING, null);
        mockMvc.perform(post("/api/v1/tickets/" + waiting.id() + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El ticket debe estar \"Terminado\" para poder confirmarlo."));

        Ticket finished = createTicket(employee, category, TicketStatus.FINISHED, agent.id());
        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(agent))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Solo el creador del ticket puede confirmar la resolución."));

        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Solo el creador del ticket puede confirmar la resolución."));

        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.confirmed_at").isNotEmpty());

        mockMvc.perform(post("/api/v1/tickets/" + finished.id() + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El ticket ya fue confirmado."));
    }

    @Test
    void closingAndReopeningMatchLegacy() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        String managerToken = token(manager);
        String employeeToken = token(employee);

        Ticket unfinished = createTicket(employee, category, TicketStatus.WAITING, null);
        mockMvc.perform(post("/api/v1/tickets/" + unfinished.id() + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El ticket debe estar \"Terminado\" antes de cerrarse."));

        Ticket unconfirmed = createTicket(employee, category, TicketStatus.FINISHED, null);
        mockMvc.perform(post("/api/v1/tickets/" + unconfirmed.id() + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El ticket no puede cerrarse hasta que el creador confirme la resolución."));

        mockMvc.perform(post("/api/v1/tickets/" + unconfirmed.id() + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(MANAGER_ONLY));

        Ticket ready = createTicket(employee, category, TicketStatus.FINISHED, null);
        jdbcTemplate.update("UPDATE tickets SET confirmed_at = now() AT TIME ZONE 'UTC' WHERE id = ?", ready.id());

        mockMvc.perform(post("/api/v1/tickets/" + ready.id() + "/reopen")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("in_progress"));

        jdbcTemplate.update("UPDATE tickets SET status = 'closed', closed_at = now() AT TIME ZONE 'UTC' WHERE id = ?", ready.id());
        mockMvc.perform(post("/api/v1/tickets/" + ready.id() + "/reopen")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("in_progress"))
                .andExpect(jsonPath("$.data.closed_at").value((Object) null))
                .andExpect(jsonPath("$.data.confirmed_at").value((Object) null))
                .andExpect(jsonPath("$.data.finished_at").value((Object) null));

        Ticket waiting = createTicket(employee, category, TicketStatus.WAITING, null);
        mockMvc.perform(post("/api/v1/tickets/" + waiting.id() + "/reopen")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("Solo los tickets cerrados o terminados pueden reabrirse."));
    }

    // --- Validación, 404 y permisos de lectura -------------------------

    @Test
    void createValidationMessagesMatchLegacy() throws Exception {
        Category category = createCategory("Hardware");
        String token = token(createUser(Role.EMPLOYEE));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El campo departamento es obligatorio."))
                .andExpect(jsonPath("$.errors.department_id[0]")
                        .value("El campo departamento es obligatorio."))
                .andExpect(jsonPath("$.errors.category_id[0]")
                        .value("El campo categoría es obligatorio."))
                .andExpect(jsonPath("$.errors.subject[0]")
                        .value("El campo asunto es obligatorio."));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": %d,
                                  "category_id": %d,
                                  "subject": "%s",
                                  "description": "Detalle"
                                }
                                """.formatted(department.id(), category.id(), "a".repeat(256))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El campo asunto no debe exceder los 255 caracteres."));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": %d,
                                  "category_id": %d,
                                  "subject": "Asunto",
                                  "description": "Detalle",
                                  "priority": 5
                                }
                                """.formatted(department.id(), category.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El valor seleccionado para prioridad es inválido."));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": 999999,
                                  "category_id": 999999,
                                  "subject": "Asunto",
                                  "description": "Detalle"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El valor seleccionado para departamento es inválido."));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": "abc",
                                  "category_id": %d,
                                  "subject": "Asunto",
                                  "description": "Detalle"
                                }
                                """.formatted(category.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El campo departamento debe ser un número entero."));
    }

    @Test
    void createDefaultsPriorityToOneAndTrimsText() throws Exception {
        Category category = createCategory("Hardware");
        String token = token(createUser(Role.EMPLOYEE));

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": %d,
                                  "category_id": %d,
                                  "subject": "  Asunto  ",
                                  "description": "  Detalle  "
                                }
                                """.formatted(department.id(), category.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.priority").value(1))
                .andExpect(jsonPath("$.data.subject").value("Asunto"))
                .andExpect(jsonPath("$.data.description").value("Detalle"));
    }

    @Test
    void updateValidationAndUnknownTicketMatchLegacy() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, null);
        String managerToken = token(manager);

        mockMvc.perform(put("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"department_id": 999999}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El valor seleccionado para departamento es inválido."));

        mockMvc.perform(put("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": 9}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El valor seleccionado para prioridad es inválido."));

        mockMvc.perform(put("/api/v1/tickets/999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No encontrado."));

        mockMvc.perform(get("/api/v1/tickets/not-a-number")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No encontrado."));
    }

    @Test
    void historyRequiresVisibility() throws Exception {
        User employee = createUser(Role.EMPLOYEE);
        User other = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(other, category, TicketStatus.WAITING, null);

        mockMvc.perform(get("/api/v1/tickets/" + ticket.id() + "/history")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(employee))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No encontrado."));
    }

    // --- Agents, comentarios y notificaciones --------------------------

    @Test
    void agentsEndpointReturnsOnlyAgentsOrderedByName() throws Exception {
        User manager = createUser(Role.MANAGER);
        createUser(Role.EMPLOYEE);
        User zoe = createUser(Role.AGENT, "Zoe", "zoe@example.com");
        User ana = createUser(Role.AGENT, "Ana", "ana@example.com");

        mockMvc.perform(get("/api/v1/agents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(ana.id()))
                .andExpect(jsonPath("$.data[0].name").value("Ana"))
                .andExpect(jsonPath("$.data[0].email").value("ana@example.com"))
                .andExpect(jsonPath("$.data[0].role").value("agent"))
                .andExpect(jsonPath("$.data[0].department_id").value(department.id()))
                .andExpect(jsonPath("$.data[1].id").value(zoe.id()));
    }

    @Test
    void commentsCountIsIncludedInShowAndList() throws Exception {
        User manager = createUser(Role.MANAGER);
        User employee = createUser(Role.EMPLOYEE);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(employee, category, TicketStatus.WAITING, null);
        jdbcTemplate.update("""
                        INSERT INTO comments (ticket_id, user_id, content, created_at, updated_at)
                        VALUES (?, ?, ?, now() AT TIME ZONE 'UTC', now() AT TIME ZONE 'UTC')
                        """,
                ticket.id(), employee.id(), "Comentario");

        mockMvc.perform(get("/api/v1/tickets/" + ticket.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comments_count").value(1));

        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].comments_count").value(1));
    }

    @Test
    void ticketNotificationsMatchLegacyRecipients() throws Exception {
        User manager1 = createUser(Role.MANAGER);
        User manager2 = createUser(Role.MANAGER, "Manager Two", "manager2@example.com");
        User employee = createUser(Role.EMPLOYEE);
        User agent = createUser(Role.AGENT);
        Category category = createCategory("Hardware");

        String employeeToken = token(employee);
        String managerToken = token(manager1);
        String agentToken = token(agent);

        String created = mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department_id": %d,
                                  "category_id": %d,
                                  "subject": "Notificación",
                                  "description": "Detalle"
                                }
                                """.formatted(department.id(), category.id())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long ticketId = id(created);

        assertThat(notificationTypes(manager1.id()))
                .containsExactly("App\\Notifications\\TicketCreatedNotification");
        assertThat(notificationTypes(manager2.id()))
                .containsExactly("App\\Notifications\\TicketCreatedNotification");
        assertThat(notificationDataTypes(manager1.id())).containsExactly("ticket_created");
        assertThat(notifications(employee.id())).isEmpty();
        assertThat(notifications(agent.id())).isEmpty();

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigned_agent_id": %d}
                                """.formatted(agent.id())))
                .andExpect(status().isOk());

        assertThat(notifications(manager1.id())).hasSize(1);
        assertThat(notificationTypes(agent.id()))
                .containsExactly("App\\Notifications\\TicketAssignedNotification");
        assertThat(notificationDataTypes(agent.id())).containsExactly("ticket_assigned");

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "finished"}
                                """))
                .andExpect(status().isOk());

        assertThat(notificationTypes(employee.id()))
                .containsExactly("App\\Notifications\\TicketStatusChangedNotification");
        assertThat(notificationDataTypes(employee.id())).containsExactly("ticket_status_changed");

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken)))
                .andExpect(status().isOk());

        assertThat(notificationTypes(agent.id()))
                .containsExactly(
                        "App\\Notifications\\TicketAssignedNotification",
                        "App\\Notifications\\TicketStatusChangedNotification"
                );

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(status().isOk());

        List<Map<String, Object>> creatorNotifications = notifications(employee.id());
        assertThat(creatorNotifications).hasSize(2);
        assertThat(creatorNotifications.get(1).get("data").toString()).contains("\"new_status\":\"closed\"");
    }

    @Test
    void closingNotifiesTheCreatorEvenWhenTheManagerIsTheCreator() throws Exception {
        User manager = createUser(Role.MANAGER);
        Category category = createCategory("Hardware");
        Ticket ticket = createTicket(manager, category, TicketStatus.FINISHED, null);
        jdbcTemplate.update("UPDATE tickets SET confirmed_at = now() AT TIME ZONE 'UTC' WHERE id = ?", ticket.id());

        mockMvc.perform(post("/api/v1/tickets/" + ticket.id() + "/close")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token(manager))))
                .andExpect(status().isOk());

        assertThat(notificationTypes(manager.id()))
                .containsExactly("App\\Notifications\\TicketStatusChangedNotification");
    }

    // --- Helpers --------------------------------------------------------

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private String token(User user) throws Exception {
        return loginToken(user.email());
    }

    private static long id(String body) {
        Number value = JsonPath.read(body, "$.data.id");
        return value.longValue();
    }

    private List<Map<String, Object>> notifications(long userId) {
        return jdbcTemplate.queryForList(
                "SELECT type, data::text AS data, read_at FROM notifications WHERE notifiable_id = ? ORDER BY created_at",
                userId
        );
    }

    private List<String> notificationTypes(long userId) {
        return notifications(userId).stream()
                .map(row -> (String) row.get("type"))
                .toList();
    }

    private List<String> notificationDataTypes(long userId) {
        return notifications(userId).stream()
                .map(row -> (String) JsonPath.read((String) row.get("data"), "$.type"))
                .toList();
    }
}
