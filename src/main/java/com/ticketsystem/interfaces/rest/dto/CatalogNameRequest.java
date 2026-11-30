package com.ticketsystem.interfaces.rest.dto;

/**
 * Payload de alta/edición de un catálogo ({@code departments} y
 * {@code categories}). Ambos usan el mismo campo {@code name}.
 */
public record CatalogNameRequest(String name) {
}
