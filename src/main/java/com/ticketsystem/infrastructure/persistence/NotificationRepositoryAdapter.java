package com.ticketsystem.infrastructure.persistence;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.ticketsystem.domain.model.Notification;
import com.ticketsystem.domain.port.out.NotificationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Inserta en la tabla {@code notifications} con el mismo formato que Laravel
 * (columna JSON y tipo morph de Eloquent). Se usa JDBC para no depender del
 * mapeo JSON de Hibernate.
 */
@Component
public class NotificationRepositoryAdapter implements NotificationRepository {

    private static final String INSERT = """
            INSERT INTO notifications
                (id, type, notifiable_type, notifiable_id, data, read_at, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?::json, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public NotificationRepositoryAdapter(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void save(Notification notification) {
        jdbcTemplate.update(
                INSERT,
                notification.id(),
                notification.type(),
                notification.notifiableType(),
                notification.notifiableId(),
                serialize(notification),
                PersistenceTimestamps.toDatabase(notification.readAt()),
                PersistenceTimestamps.toDatabase(notification.createdAt()),
                PersistenceTimestamps.toDatabase(notification.updatedAt())
        );
    }

    private String serialize(Notification notification) {
        try {
            return objectMapper.writeValueAsString(notification.data());
        } catch (JacksonException exception) {
            throw new IllegalStateException("No se pudo serializar la notificación.", exception);
        }
    }
}
