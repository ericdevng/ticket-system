package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.User;

/**
 * Elemento de {@code GET /api/v1/agents}: mismas columnas que seleccionaba el
 * backend Laravel.
 */
public record AgentResponse(
        Long id,
        String name,
        String email,
        String role,
        Long departmentId
) {

    public static AgentResponse from(User user) {
        return new AgentResponse(
                user.id(),
                user.name(),
                user.email(),
                user.role().code(),
                user.departmentId()
        );
    }
}
