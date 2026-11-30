package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.User;

final class UserPersistenceMapper {

    private UserPersistenceMapper() {
    }

    static User toDomain(UserEntity entity) {
        Role role = Role.fromCode(entity.getRole())
                .orElseThrow(() -> new IllegalStateException("Rol desconocido en base de datos: " + entity.getRole()));
        return new User(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getPassword(),
                role,
                entity.getDepartmentId(),
                PersistenceTimestamps.fromDatabase(entity.getEmailVerifiedAt()),
                PersistenceTimestamps.fromDatabase(entity.getCreatedAt()),
                PersistenceTimestamps.fromDatabase(entity.getUpdatedAt())
        );
    }

    static UserEntity toEntity(User user) {
        UserEntity entity = new UserEntity();
        entity.setId(user.id());
        entity.setName(user.name());
        entity.setEmail(user.email());
        entity.setPassword(user.passwordHash());
        entity.setRole(user.role().code());
        entity.setDepartmentId(user.departmentId());
        entity.setEmailVerifiedAt(PersistenceTimestamps.toDatabase(user.emailVerifiedAt()));
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(user.createdAt()));
        entity.setUpdatedAt(PersistenceTimestamps.toDatabase(user.updatedAt()));
        return entity;
    }
}
