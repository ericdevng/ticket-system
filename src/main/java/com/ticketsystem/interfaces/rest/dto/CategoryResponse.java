package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.Category;

import java.time.Instant;

public record CategoryResponse(
        Long id,
        String name,
        Instant createdAt,
        Instant updatedAt
) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.id(),
                category.name(),
                category.createdAt(),
                category.updatedAt()
        );
    }
}
