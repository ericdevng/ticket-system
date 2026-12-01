package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.Department;

/**
 * Relación mínima que expone la API para departamento/categoría.
 */
public record NamedEntityResponse(
        Long id,
        String name
) {

    public static NamedEntityResponse from(Department department) {
        return new NamedEntityResponse(department.id(), department.name());
    }

    public static NamedEntityResponse from(Category category) {
        return new NamedEntityResponse(category.id(), category.name());
    }
}
