package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Department;

final class DepartmentPersistenceMapper {

    private DepartmentPersistenceMapper() {
    }

    static Department toDomain(DepartmentEntity entity) {
        return new Department(
                entity.getId(),
                entity.getName(),
                PersistenceTimestamps.fromDatabase(entity.getCreatedAt()),
                PersistenceTimestamps.fromDatabase(entity.getUpdatedAt())
        );
    }

    static DepartmentEntity toEntity(Department department) {
        DepartmentEntity entity = new DepartmentEntity();
        entity.setId(department.id());
        entity.setName(department.name());
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(department.createdAt()));
        entity.setUpdatedAt(PersistenceTimestamps.toDatabase(department.updatedAt()));
        return entity;
    }
}
