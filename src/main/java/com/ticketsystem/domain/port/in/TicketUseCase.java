package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;
import com.ticketsystem.domain.model.TicketFilter;
import com.ticketsystem.domain.model.TicketHistoryEntry;
import com.ticketsystem.domain.model.TicketPage;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.model.User;

import java.util.List;

/**
 * Casos de uso del ciclo de vida de un ticket, equivalentes al TicketService
 * legado.
 */
public interface TicketUseCase {

    TicketPage list(User viewer, TicketFilter filter, int page, int perPage);

    /**
     * Recupera el ticket o lanza 404 (equivalente al route model binding).
     */
    Ticket get(Long id);

    TicketDetails show(User viewer, Ticket ticket);

    TicketDetails create(User actor, CreateTicketCommand command);

    TicketDetails update(User actor, Ticket ticket, UpdateTicketCommand command);

    TicketDetails assign(User actor, Ticket ticket, Long assignedAgentId);

    TicketDetails accept(User actor, Ticket ticket);

    TicketDetails changeStatus(User actor, Ticket ticket, TicketStatus newStatus);

    TicketDetails confirmResolved(User actor, Ticket ticket);

    TicketDetails close(User actor, Ticket ticket);

    TicketDetails reopen(User actor, Ticket ticket);

    List<TicketHistoryEntry> history(User viewer, Ticket ticket);
}
