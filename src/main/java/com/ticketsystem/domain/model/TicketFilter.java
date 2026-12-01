package com.ticketsystem.domain.model;

/**
 * Filtros del listado de tickets. Todos son opcionales; el estado se mantiene
 * como texto para que un valor desconocido simplemente no devuelva resultados
 * (igual que el backend Laravel).
 */
public record TicketFilter(
        String status,
        Integer priority,
        Long departmentId,
        Long categoryId,
        Long assignedAgentId,
        String search
) {
}
