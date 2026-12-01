package com.ticketsystem.domain.model;

import java.util.List;

/**
 * Página de tickets con los datos que necesita el envelope paginado.
 */
public record TicketPage(
        List<TicketDetails> items,
        long total,
        int currentPage,
        int perPage
) {

    public int lastPage() {
        return perPage <= 0 ? 1 : Math.max(1, (int) Math.ceil((double) total / perPage));
    }
}
