package com.ticketsystem.domain.exception;

/**
 * Recurso inexistente (equivalente al ModelNotFoundException de Laravel).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException() {
        super("No encontrado.");
    }
}
