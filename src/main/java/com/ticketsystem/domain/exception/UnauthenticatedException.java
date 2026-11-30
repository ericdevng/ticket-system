package com.ticketsystem.domain.exception;

/**
 * El token no es válido, expiró o el usuario ya no existe.
 */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException() {
        super("Unauthenticated.");
    }
}
