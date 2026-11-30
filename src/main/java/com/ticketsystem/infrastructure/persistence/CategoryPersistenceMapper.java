package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Category;

final class CategoryPersistenceMapper {

    private CategoryPersistenceMapper() {
    }

    static Category toDomain(CategoryEntity entity) {
        return new Category(
                entity.getId(),
                entity.getName(),
                PersistenceTimestamps.fromDatabase(entity.getCreatedAt()),
                PersistenceTimestamps.fromDatabase(entity.getUpdatedAt())
        );
    }

    static CategoryEntity toEntity(Category category) {
        CategoryEntity entity = new CategoryEntity();
        entity.setId(category.id());
        entity.setName(category.name());
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(category.createdAt()));
        entity.setUpdatedAt(PersistenceTimestamps.toDatabase(category.updatedAt()));
        return entity;
    }
}
