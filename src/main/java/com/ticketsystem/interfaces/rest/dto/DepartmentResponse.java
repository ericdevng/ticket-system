package com.ticketsystem.interfaces.rest.dto;

import com.ticketsystem.domain.model.Department;

import java.time.Instant;

public record DepartmentResponse(
        Long id,
        String name,
        Instant createdAt,
        Instant updatedAt
) {

    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.id(),
                department.name(),
                department.createdAt(),
                department.updatedAt()
        );
    }
}
