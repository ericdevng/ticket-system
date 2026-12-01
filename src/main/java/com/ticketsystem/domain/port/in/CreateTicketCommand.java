package com.ticketsystem.domain.port.in;

/**
 * Datos validados para crear un ticket.
 */
public record CreateTicketCommand(
        Long departmentId,
        Long categoryId,
        String subject,
        String description,
        int priority
) {
}
