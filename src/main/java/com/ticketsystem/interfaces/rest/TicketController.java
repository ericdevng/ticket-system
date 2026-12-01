package com.ticketsystem.interfaces.rest;

import tools.jackson.databind.JsonNode;
import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;
import com.ticketsystem.domain.model.TicketFilter;
import com.ticketsystem.domain.model.TicketPage;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.CreateTicketCommand;
import com.ticketsystem.domain.port.in.TicketUseCase;
import com.ticketsystem.domain.port.in.UpdateTicketCommand;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import com.ticketsystem.interfaces.rest.dto.PaginatedResponse;
import com.ticketsystem.interfaces.rest.dto.TicketHistoryResponse;
import com.ticketsystem.interfaces.rest.dto.TicketResponse;
import com.ticketsystem.interfaces.rest.validation.TicketRequestValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketUseCase ticketUseCase;
    private final TicketRequestValidator requestValidator;

    public TicketController(TicketUseCase ticketUseCase, TicketRequestValidator requestValidator) {
        this.ticketUseCase = ticketUseCase;
        this.requestValidator = requestValidator;
    }

    @GetMapping
    public PaginatedResponse<TicketResponse> index(
            @AuthenticationPrincipal User viewer,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(name = "department_id", required = false) String departmentId,
            @RequestParam(name = "category_id", required = false) String categoryId,
            @RequestParam(name = "assigned_agent_id", required = false) String assignedAgentId,
            @RequestParam(required = false) String search,
            @RequestParam(name = "per_page", required = false) String perPage,
            @RequestParam(required = false) String page
    ) {
        TicketFilter filter = new TicketFilter(
                blankToNull(status),
                parseInt(priority),
                parseLong(departmentId),
                parseLong(categoryId),
                parseLong(assignedAgentId),
                blankToNull(search)
        );

        TicketPage result = ticketUseCase.list(
                viewer,
                filter,
                positiveInt(page, 1),
                positiveInt(perPage, 15)
        );

        List<TicketResponse> data = result.items().stream()
                .map(TicketResponse::from)
                .toList();

        return PaginatedResponse.of(
                data,
                result.currentPage(),
                result.lastPage(),
                result.perPage(),
                result.total()
        );
    }

    @PostMapping
    public ResponseEntity<ApiSuccessResponse<TicketResponse>> store(
            @AuthenticationPrincipal User actor,
            @RequestBody JsonNode body
    ) {
        CreateTicketCommand command = requestValidator.validateCreate(body);
        TicketDetails created = ticketUseCase.create(actor, command);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiSuccessResponse.ok("Ticket creado.", TicketResponse.from(created)));
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<TicketResponse> show(
            @AuthenticationPrincipal User viewer,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));
        return ApiSuccessResponse.ok(TicketResponse.from(ticketUseCase.show(viewer, ticket)));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiSuccessResponse<TicketResponse> update(
            @AuthenticationPrincipal User actor,
            @PathVariable String id,
            @RequestBody JsonNode body
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));
        UpdateTicketCommand command = requestValidator.validateUpdate(body);

        return ApiSuccessResponse.ok(
                "Ticket actualizado.",
                TicketResponse.from(ticketUseCase.update(actor, ticket, command))
        );
    }

    @PostMapping("/{id}/assign")
    public ApiSuccessResponse<TicketResponse> assign(
            @AuthenticationPrincipal User actor,
            @PathVariable String id,
            @RequestBody JsonNode body
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));
        Long assignedAgentId = requestValidator.validateAssign(body);

        return ApiSuccessResponse.ok(
                "Asignación actualizada.",
                TicketResponse.from(ticketUseCase.assign(actor, ticket, assignedAgentId))
        );
    }

    @PostMapping("/{id}/accept")
    public ApiSuccessResponse<TicketResponse> accept(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));

        return ApiSuccessResponse.ok(
                "Ticket aceptado.",
                TicketResponse.from(ticketUseCase.accept(actor, ticket))
        );
    }

    @PostMapping("/{id}/status")
    public ApiSuccessResponse<TicketResponse> changeStatus(
            @AuthenticationPrincipal User actor,
            @PathVariable String id,
            @RequestBody JsonNode body
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));
        TicketStatus status = requestValidator.validateChangeStatus(body);

        return ApiSuccessResponse.ok(
                "Estado actualizado.",
                TicketResponse.from(ticketUseCase.changeStatus(actor, ticket, status))
        );
    }

    @PostMapping("/{id}/confirm")
    public ApiSuccessResponse<TicketResponse> confirmResolved(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));

        return ApiSuccessResponse.ok(
                "Resolución confirmada.",
                TicketResponse.from(ticketUseCase.confirmResolved(actor, ticket))
        );
    }

    @PostMapping("/{id}/close")
    public ApiSuccessResponse<TicketResponse> close(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));

        return ApiSuccessResponse.ok(
                "Ticket cerrado.",
                TicketResponse.from(ticketUseCase.close(actor, ticket))
        );
    }

    @PostMapping("/{id}/reopen")
    public ApiSuccessResponse<TicketResponse> reopen(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));

        return ApiSuccessResponse.ok(
                "Ticket reabierto.",
                TicketResponse.from(ticketUseCase.reopen(actor, ticket))
        );
    }

    @GetMapping("/{id}/history")
    public ApiSuccessResponse<List<TicketHistoryResponse>> history(
            @AuthenticationPrincipal User viewer,
            @PathVariable String id
    ) {
        Ticket ticket = ticketUseCase.get(parseId(id));

        List<TicketHistoryResponse> history = ticketUseCase.history(viewer, ticket).stream()
                .map(TicketHistoryResponse::from)
                .toList();

        return ApiSuccessResponse.ok(history);
    }

    private static Long parseId(String raw) {
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException exception) {
            throw new ResourceNotFoundException();
        }
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static Integer parseInt(String value) {
        String raw = blankToNull(value);
        if (raw == null) {
            return null;
        }
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Long parseLong(String value) {
        String raw = blankToNull(value);
        if (raw == null) {
            return null;
        }
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static int positiveInt(String value, int fallback) {
        String raw = blankToNull(value);
        if (raw == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(raw);
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
