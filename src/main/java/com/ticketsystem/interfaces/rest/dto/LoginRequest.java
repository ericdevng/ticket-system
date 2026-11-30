package com.ticketsystem.interfaces.rest.dto;

public record LoginRequest(
        String email,
        String password
) {
}
