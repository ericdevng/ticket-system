package com.ticketsystem.interfaces.rest.dto;

import java.util.List;

public record PaginatedResponse<T>(
        boolean success,
        String message,
        List<T> data,
        PageMeta meta
) {

    public static <T> PaginatedResponse<T> of(
            List<T> data,
            int currentPage,
            int lastPage,
            int perPage,
            long total
    ) {
        return new PaginatedResponse<>(
                true,
                "OK",
                data,
                new PageMeta(currentPage, Math.max(1, lastPage), perPage, total)
        );
    }
}
