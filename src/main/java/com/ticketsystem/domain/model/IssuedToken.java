package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Token JWT emitido a un usuario.
 */
public record IssuedToken(
        String token,
        String jti,
        Instant expiresAt
) {
}
