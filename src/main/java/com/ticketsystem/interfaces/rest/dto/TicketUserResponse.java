package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.TicketUserSummary;

public record TicketUserResponse(
        Long id,
        String name,
        String email,
        String role
) {

    public static TicketUserResponse from(TicketUserSummary user) {
        return user == null ? null : new TicketUserResponse(
                user.id(),
                user.name(),
                user.email(),
                user.role().code()
        );
    }
}
