package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.Role;

/**
 * Datos necesarios para registrar un usuario.
 */
public record RegisterCommand(
        String name,
        String email,
        String password,
        Role role,
        Long departmentId
) {
}
