package com.ticketsystem.interfaces.rest.dto;

/**
 * Payload de {@code POST /api/v1/auth/register}. Los nombres snake_case se
 * mapean globalmente con Jackson.
 */
public record RegisterRequest(
        String name,
        String email,
        String password,
        String passwordConfirmation,
        String role,
        Long departmentId
) {
}
