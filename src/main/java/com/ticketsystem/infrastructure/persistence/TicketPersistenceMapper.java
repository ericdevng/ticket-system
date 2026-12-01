package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketStatus;

final class TicketPersistenceMapper {

    private TicketPersistenceMapper() {
    }

    static Ticket toDomain(TicketEntity entity) {
        TicketStatus status = TicketStatus.fromCode(entity.getStatus())
                .orElseThrow(() -> new IllegalStateException("Estado desconocido en base de datos: " + entity.getStatus()));
        return new Ticket(
                entity.getId(),
                entity.getCreatorId(),
                entity.getDepartmentId(),
                entity.getCategoryId(),
                entity.getAssignedAgentId(),
                entity.getSubject(),
                entity.getDescription(),
                entity.getPriority(),
                status,
                PersistenceTimestamps.fromDatabase(entity.getFinishedAt()),
                PersistenceTimestamps.fromDatabase(entity.getConfirmedAt()),
                PersistenceTimestamps.fromDatabase(entity.getClosedAt()),
                PersistenceTimestamps.fromDatabase(entity.getCreatedAt()),
                PersistenceTimestamps.fromDatabase(entity.getUpdatedAt())
        );
    }

    static TicketEntity toEntity(Ticket ticket) {
        TicketEntity entity = new TicketEntity();
        entity.setId(ticket.id());
        entity.setCreatorId(ticket.creatorId());
        entity.setDepartmentId(ticket.departmentId());
        entity.setCategoryId(ticket.categoryId());
        entity.setAssignedAgentId(ticket.assignedAgentId());
        entity.setSubject(ticket.subject());
        entity.setDescription(ticket.description());
        entity.setPriority(ticket.priority());
        entity.setStatus(ticket.status().code());
        entity.setFinishedAt(PersistenceTimestamps.toDatabase(ticket.finishedAt()));
        entity.setConfirmedAt(PersistenceTimestamps.toDatabase(ticket.confirmedAt()));
        entity.setClosedAt(PersistenceTimestamps.toDatabase(ticket.closedAt()));
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(ticket.createdAt()));
        entity.setUpdatedAt(PersistenceTimestamps.toDatabase(ticket.updatedAt()));
        return entity;
    }
}
