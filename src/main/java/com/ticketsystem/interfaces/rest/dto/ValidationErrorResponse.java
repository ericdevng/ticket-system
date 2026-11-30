package com.ticketsystem.interfaces.rest.dto;

import java.util.List;
import java.util.Map;

/**
 * Forma exacta que Laravel devuelve para errores de validación: sin campo
 * {@code success}, con el primer mensaje y el detalle por campo.
 */
public record ValidationErrorResponse(
        String message,
        Map<String, List<String>> errors
) {
}
