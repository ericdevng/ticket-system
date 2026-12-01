package com.ticketsystem.interfaces.rest.dto;

/**
 * Metadatos del envelope paginado de Laravel.
 */
public record PageMeta(
        int currentPage,
        int lastPage,
        int perPage,
        long total
) {
}
