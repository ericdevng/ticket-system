package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.User;

/**
 * Resultado de autenticación: el usuario y el token emitido.
 */
public record AuthResult(User user, String token) {
}
