package com.ticketsystem.infrastructure.persistence;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

final class PersistenceTimestamps {

    private PersistenceTimestamps() {
    }

    static LocalDateTime toDatabase(Instant instant) {
        // Las columnas son TIMESTAMP(0): se normaliza a segundos para que la
        // respuesta inmediata y la lectura posterior coincidan.
        return instant == null
                ? null
                : LocalDateTime.ofInstant(instant.truncatedTo(ChronoUnit.SECONDS), ZoneOffset.UTC);
    }

    static Instant fromDatabase(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.toInstant(ZoneOffset.UTC);
    }
}
