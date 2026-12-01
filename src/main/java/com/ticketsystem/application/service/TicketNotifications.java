package com.ticketsystem.application.service;

import com.ticketsystem.domain.model.Notification;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketStatus;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Construye las notificaciones del flujo de tickets con exactamente la misma
 * forma que guardaba Laravel en la tabla {@code notifications}.
 */
final class TicketNotifications {

    private static final String NOTIFIABLE_TYPE = "App\\Models\\User";
    private static final String TYPE_CREATED = "App\\Notifications\\TicketCreatedNotification";
    private static final String TYPE_ASSIGNED = "App\\Notifications\\TicketAssignedNotification";
    private static final String TYPE_STATUS_CHANGED = "App\\Notifications\\TicketStatusChangedNotification";

    private TicketNotifications() {
    }

    static Notification ticketCreated(Ticket ticket, long recipientId, Instant now) {
        Map<String, Object> data = base(TYPE_CREATED_SIMPLE, ticket);
        data.put("message", "Nuevo ticket #" + ticket.id() + ": " + ticket.subject());
        return notification(TYPE_CREATED, recipientId, data, now);
    }

    static Notification ticketAssigned(Ticket ticket, long recipientId, Instant now) {
        Map<String, Object> data = base(TYPE_ASSIGNED_SIMPLE, ticket);
        data.put("message", "Ticket #" + ticket.id() + " asignado a ti");
        return notification(TYPE_ASSIGNED, recipientId, data, now);
    }

    static Notification ticketStatusChanged(
            Ticket ticket,
            long recipientId,
            TicketStatus oldStatus,
            String newStatus,
            Instant now
    ) {
        Map<String, Object> data = base(TYPE_STATUS_CHANGED_SIMPLE, ticket);
        data.put("old_status", oldStatus.code());
        data.put("new_status", newStatus);
        data.put("message", "Ticket #" + ticket.id() + ": estado cambió de \""
                + oldStatus.code() + "\" a \"" + newStatus + "\"");
        return notification(TYPE_STATUS_CHANGED, recipientId, data, now);
    }

    private static final String TYPE_CREATED_SIMPLE = "ticket_created";
    private static final String TYPE_ASSIGNED_SIMPLE = "ticket_assigned";
    private static final String TYPE_STATUS_CHANGED_SIMPLE = "ticket_status_changed";

    private static Map<String, Object> base(String type, Ticket ticket) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("type", type);
        data.put("ticket_id", ticket.id());
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", ticket.id());
        summary.put("subject", ticket.subject());
        summary.put("status", ticket.status().code());
        summary.put("priority", ticket.priority());
        data.put("ticket", summary);
        return data;
    }

    private static Notification notification(
            String type,
            long recipientId,
            Map<String, Object> data,
            Instant now
    ) {
        return new Notification(
                UUID.randomUUID(),
                type,
                NOTIFIABLE_TYPE,
                recipientId,
                data,
                null,
                now,
                now
        );
    }
}
