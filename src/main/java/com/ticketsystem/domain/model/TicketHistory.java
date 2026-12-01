package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Entrada del historial de un ticket.
 */
public record TicketHistory(
        Long id,
        Long ticketId,
        Long userId,
        String action,
        String oldValue,
        String newValue,
        Instant createdAt,
        Instant updatedAt
) {
}
