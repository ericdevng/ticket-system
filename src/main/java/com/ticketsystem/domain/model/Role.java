package com.ticketsystem.domain.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Roles de usuario del sistema. El código es el valor persistido y expuesto
 * por la API (igual que el proyecto Laravel original).
 */
public enum Role {
    EMPLOYEE("employee"),
    AGENT("agent"),
    MANAGER("manager");

    private final String code;

    Role(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static Optional<Role> fromCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(role -> role.code.equals(code))
                .findFirst();
    }
}
