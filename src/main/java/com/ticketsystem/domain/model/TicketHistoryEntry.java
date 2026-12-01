package com.ticketsystem.domain.model;

/**
 * Entrada del historial con el usuario que realizó la acción.
 */
public record TicketHistoryEntry(
        TicketHistory history,
        TicketUserSummary user
) {
}
