package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.TicketHistory;

final class TicketHistoryPersistenceMapper {

    private TicketHistoryPersistenceMapper() {
    }

    static TicketHistory toDomain(TicketHistoryEntity entity) {
        return new TicketHistory(
                entity.getId(),
                entity.getTicketId(),
                entity.getUserId(),
                entity.getAction(),
                entity.getOldValue(),
                entity.getNewValue(),
                PersistenceTimestamps.fromDatabase(entity.getCreatedAt()),
                PersistenceTimestamps.fromDatabase(entity.getUpdatedAt())
        );
    }

    static TicketHistoryEntity toEntity(TicketHistory history) {
        TicketHistoryEntity entity = new TicketHistoryEntity();
        entity.setId(history.id());
        entity.setTicketId(history.ticketId());
        entity.setUserId(history.userId());
        entity.setAction(history.action());
        entity.setOldValue(history.oldValue());
        entity.setNewValue(history.newValue());
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(history.createdAt()));
        entity.setUpdatedAt(PersistenceTimestamps.toDatabase(history.updatedAt()));
        return entity;
    }
}
