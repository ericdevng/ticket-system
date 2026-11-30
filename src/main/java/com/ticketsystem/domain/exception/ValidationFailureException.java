package com.ticketsystem.domain.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Error de validación con la misma forma que devuelve Laravel: un mensaje
 * resumen y un mapa de errores por campo.
 */
public class ValidationFailureException extends RuntimeException {

    private final Map<String, List<String>> errors;

    public ValidationFailureException(Map<String, List<String>> errors) {
        super(firstMessage(errors));
        Map<String, List<String>> copy = new LinkedHashMap<>();
        errors.forEach((field, messages) -> copy.put(field, List.copyOf(messages)));
        this.errors = Collections.unmodifiableMap(copy);
    }

    public static ValidationFailureException of(String field, String message) {
        Map<String, List<String>> errors = new LinkedHashMap<>();
        errors.put(field, List.of(message));
        return new ValidationFailureException(errors);
    }

    public Map<String, List<String>> errors() {
        return errors;
    }

    private static String firstMessage(Map<String, List<String>> errors) {
        return errors.values().stream()
                .flatMap(List::stream)
                .findFirst()
                .orElse("The given data was invalid.");
    }

    @Override
    public String toString() {
        return "ValidationFailureException{errors=" + errors + '}';
    }

    public String summary() {
        return errors.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.joining(", "));
    }
}
