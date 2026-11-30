package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Departamento al que pertenecen los usuarios y los tickets.
 */
public record Department(
        Long id,
        String name,
        Instant createdAt,
        Instant updatedAt
) {
}
