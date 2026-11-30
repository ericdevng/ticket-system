package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Categoría de los tickets.
 */
public record Category(
        Long id,
        String name,
        Instant createdAt,
        Instant updatedAt
) {
}
