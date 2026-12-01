package com.ticketsystem.domain.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Estados del ciclo de vida de un ticket. El código es el valor persistido y
 * expuesto por la API.
 */
public enum TicketStatus {
    WAITING("waiting"),
    IN_PROGRESS("in_progress"),
    FINISHED("finished"),
    CLOSED("closed");

    private final String code;

    TicketStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static Optional<TicketStatus> fromCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(status -> status.code.equals(code))
                .findFirst();
    }
}
