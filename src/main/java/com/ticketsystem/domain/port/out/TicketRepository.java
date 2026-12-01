package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;
import com.ticketsystem.domain.model.TicketFilter;
import com.ticketsystem.domain.model.TicketPage;
import com.ticketsystem.domain.model.User;

import java.util.Optional;

public interface TicketRepository {

    TicketPage findVisible(TicketFilter filter, User viewer, int page, int perPage);

    Optional<Ticket> findById(Long id);

    Ticket save(Ticket ticket);

    /**
     * Carga las relaciones y el conteo de comentarios de un ticket.
     */
    TicketDetails details(Ticket ticket);
}
