package com.ticketsystem.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Notificación persistida para un usuario. El contenido ({@code data}) sigue la
 * forma que guardaba Laravel en la tabla {@code notifications}.
 */
public record Notification(
        UUID id,
        String type,
        String notifiableType,
        Long notifiableId,
        Map<String, Object> data,
        Instant readAt,
        Instant createdAt,
        Instant updatedAt
) {
}
