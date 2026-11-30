package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.port.in.AuthResult;

public record AuthResponse(UserResponse user, String token) {

    public static AuthResponse from(AuthResult result) {
        return new AuthResponse(UserResponse.from(result.user()), result.token());
    }
}
