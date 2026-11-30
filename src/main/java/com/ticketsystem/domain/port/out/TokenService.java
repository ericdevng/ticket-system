package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.IssuedToken;
import com.ticketsystem.domain.model.TokenClaims;
import com.ticketsystem.domain.model.User;

import java.util.Optional;

public interface TokenService {

    IssuedToken issue(User user);

    /**
     * Valida firma, expiración e issuer. Devuelve vacío si el token no es
     * válido.
     */
    Optional<TokenClaims> parse(String token);
}
