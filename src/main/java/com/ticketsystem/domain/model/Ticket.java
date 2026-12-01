package com.ticketsystem.domain.model;

import java.time.Instant;

/**
 * Ticket de soporte. Las relaciones se guardan como identificadores; el
 * modelo de lectura {@link TicketDetails} añade los datos que expone la API.
 */
public record Ticket(
        Long id,
        Long creatorId,
        Long departmentId,
        Long categoryId,
        Long assignedAgentId,
        String subject,
        String description,
        int priority,
        TicketStatus status,
        Instant finishedAt,
        Instant confirmedAt,
        Instant closedAt,
        Instant createdAt,
        Instant updatedAt
) {

    public static final int PRIORITY_LOW = 1;
    public static final int PRIORITY_MEDIUM = 2;
    public static final int PRIORITY_HIGH = 3;
    public static final int PRIORITY_CRITICAL = 4;

    public boolean isWaiting() {
        return status == TicketStatus.WAITING;
    }

    public boolean isInProgress() {
        return status == TicketStatus.IN_PROGRESS;
    }

    public boolean isFinished() {
        return status == TicketStatus.FINISHED;
    }

    public boolean isClosed() {
        return status == TicketStatus.CLOSED;
    }

    public boolean isFinishedOrClosed() {
        return status == TicketStatus.FINISHED || status == TicketStatus.CLOSED;
    }

    public boolean isAssignedTo(Long userId) {
        return userId != null && userId.equals(assignedAgentId);
    }

    public boolean isCreatedBy(Long userId) {
        return userId != null && userId.equals(creatorId);
    }

    public Ticket withStatus(TicketStatus newStatus) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, assignedAgentId, subject, description,
                priority, newStatus, finishedAt, confirmedAt, closedAt, createdAt, updatedAt
        );
    }

    public Ticket withAssignedAgent(Long newAssignedAgentId) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, newAssignedAgentId, subject, description,
                priority, status, finishedAt, confirmedAt, closedAt, createdAt, updatedAt
        );
    }

    public Ticket withFinishedAt(Instant newFinishedAt) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, assignedAgentId, subject, description,
                priority, status, newFinishedAt, confirmedAt, closedAt, createdAt, updatedAt
        );
    }

    public Ticket withConfirmedAt(Instant newConfirmedAt) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, assignedAgentId, subject, description,
                priority, status, finishedAt, newConfirmedAt, closedAt, createdAt, updatedAt
        );
    }

    public Ticket withClosedAt(Instant newClosedAt) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, assignedAgentId, subject, description,
                priority, status, finishedAt, confirmedAt, newClosedAt, createdAt, updatedAt
        );
    }

    public Ticket withUpdatedAt(Instant newUpdatedAt) {
        return new Ticket(
                id, creatorId, departmentId, categoryId, assignedAgentId, subject, description,
                priority, status, finishedAt, confirmedAt, closedAt, createdAt, newUpdatedAt
        );
    }
}
