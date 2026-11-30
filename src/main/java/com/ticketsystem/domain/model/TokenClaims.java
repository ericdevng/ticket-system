package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Contenido validado de un token JWT.
 */
public record TokenClaims(
        String jti,
        Long userId,
        String email,
        Role role,
        Instant expiresAt
) {
}
