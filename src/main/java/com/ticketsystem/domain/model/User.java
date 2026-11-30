package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Usuario del sistema. El dominio guarda el hash de la contraseña, nunca la
 * contraseña en claro.
 */
public record User(
        Long id,
        String name,
        String email,
        String passwordHash,
        Role role,
        Long departmentId,
        Instant emailVerifiedAt,
        Instant createdAt,
        Instant updatedAt
) {

    public boolean isManager() {
        return role == Role.MANAGER;
    }

    public boolean isAgent() {
        return role == Role.AGENT;
    }

    public boolean isEmployee() {
        return role == Role.EMPLOYEE;
    }
}
