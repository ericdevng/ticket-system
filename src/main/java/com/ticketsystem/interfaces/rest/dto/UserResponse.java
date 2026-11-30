package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.User;

import java.time.Instant;

/**
 * Representación JSON del usuario, equivalente a la serialización Eloquent
 * (sin password ni remember_token).
 */
public record UserResponse(
        Long id,
        String name,
        String email,
        Instant emailVerifiedAt,
        String role,
        Long departmentId,
        Instant createdAt,
        Instant updatedAt
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.id(),
                user.name(),
                user.email(),
                user.emailVerifiedAt(),
                user.role().code(),
                user.departmentId(),
                user.createdAt(),
                user.updatedAt()
        );
    }
}
