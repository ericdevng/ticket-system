package com.ticketsystem.interfaces.rest.dto;

/**
 * Envelope de error de negocio del backend Laravel.
 */
public record ApiErrorResponse(
        boolean success,
        String message,
        Object errors
) {

    public static ApiErrorResponse of(String message) {
        return new ApiErrorResponse(false, message, null);
    }
}
