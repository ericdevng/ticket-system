package com.ticketsystem.domain.model;

/**
 * Datos mínimos de un usuario incrustados en un ticket o en el historial.
 */
public record TicketUserSummary(
        Long id,
        String name,
        String email,
        Role role
) {
}
