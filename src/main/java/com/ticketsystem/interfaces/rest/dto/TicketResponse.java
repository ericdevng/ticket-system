package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;

import java.time.Instant;

/**
 * Serialización del ticket equivalente a la de Eloquent: atributos, relaciones
 * cargadas ({@code creator}, {@code department}, {@code category},
 * {@code assigned_agent}) y {@code comments_count}.
 */
public record TicketResponse(
        Long id,
        Long creatorId,
        Long departmentId,
        Long categoryId,
        Long assignedAgentId,
        String subject,
        String description,
        int priority,
        String status,
        Instant finishedAt,
        Instant confirmedAt,
        Instant closedAt,
        Instant createdAt,
        Instant updatedAt,
        TicketUserResponse creator,
        NamedEntityResponse department,
        NamedEntityResponse category,
        TicketUserResponse assignedAgent,
        long commentsCount
) {

    public static TicketResponse from(TicketDetails details) {
        Ticket ticket = details.ticket();
        return new TicketResponse(
                ticket.id(),
                ticket.creatorId(),
                ticket.departmentId(),
                ticket.categoryId(),
                ticket.assignedAgentId(),
                ticket.subject(),
                ticket.description(),
                ticket.priority(),
                ticket.status().code(),
                ticket.finishedAt(),
                ticket.confirmedAt(),
                ticket.closedAt(),
                ticket.createdAt(),
                ticket.updatedAt(),
                TicketUserResponse.from(details.creator()),
                NamedEntityResponse.from(details.department()),
                NamedEntityResponse.from(details.category()),
                TicketUserResponse.from(details.assignedAgent()),
                details.commentsCount()
        );
    }
}
