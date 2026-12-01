package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.TicketHistory;
import com.ticketsystem.domain.model.TicketHistoryEntry;

import java.time.Instant;

public record TicketHistoryResponse(
        Long id,
        Long ticketId,
        Long userId,
        String action,
        String oldValue,
        String newValue,
        Instant createdAt,
        Instant updatedAt,
        TicketUserResponse user
) {

    public static TicketHistoryResponse from(TicketHistoryEntry entry) {
        TicketHistory history = entry.history();
        return new TicketHistoryResponse(
                history.id(),
                history.ticketId(),
                history.userId(),
                history.action(),
                history.oldValue(),
                history.newValue(),
                history.createdAt(),
                history.updatedAt(),
                TicketUserResponse.from(entry.user())
        );
    }
}
