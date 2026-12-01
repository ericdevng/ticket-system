package com.ticketsystem.domain.model;

/**
 * Modelo de lectura de un ticket con las relaciones que expone la API.
 */
public record TicketDetails(
        Ticket ticket,
        TicketUserSummary creator,
        Department department,
        Category category,
        TicketUserSummary assignedAgent,
        long commentsCount
) {
}
