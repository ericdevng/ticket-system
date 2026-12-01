package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.TicketHistory;
import com.ticketsystem.domain.model.TicketHistoryEntry;

import java.util.List;

public interface TicketHistoryRepository {

    TicketHistory save(TicketHistory history);

    List<TicketHistoryEntry> findByTicketId(Long ticketId);
}
