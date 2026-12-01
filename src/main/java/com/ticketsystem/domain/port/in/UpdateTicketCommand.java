package com.ticketsystem.domain.port.in;

/**
 * Campos editables de un ticket. Un valor {@code null} significa que el campo
 * no venía en la petición y no debe modificarse.
 */
public record UpdateTicketCommand(
        Long departmentId,
        Long categoryId,
        String subject,
        String description,
        Integer priority
) {
}
