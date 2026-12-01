package com.ticketsystem.application.service;

import com.ticketsystem.domain.exception.BusinessException;
import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;
import com.ticketsystem.domain.model.TicketFilter;
import com.ticketsystem.domain.model.TicketHistory;
import com.ticketsystem.domain.model.TicketHistoryEntry;
import com.ticketsystem.domain.model.TicketPage;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.CreateTicketCommand;
import com.ticketsystem.domain.port.in.TicketUseCase;
import com.ticketsystem.domain.port.in.UpdateTicketCommand;
import com.ticketsystem.domain.port.out.NotificationRepository;
import com.ticketsystem.domain.port.out.TicketHistoryRepository;
import com.ticketsystem.domain.port.out.TicketRepository;
import com.ticketsystem.domain.port.out.UserRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Ciclo de vida de los tickets. Reproduce exactamente las reglas, mensajes y
 * el orden del historial/notificaciones del TicketService legado.
 */
public class TicketService implements TicketUseCase {

    static final String MANAGER_ONLY = "Solo el gerente puede realizar esta acción.";
    static final String CANNOT_REASSIGN = "Un ticket terminado o cerrado no puede reasignarse.";
    static final String ASSIGN_AGENT_ONLY = "El ticket solo puede asignarse a un agente.";
    static final String NOT_YOUR_TICKET = "Este ticket no te pertenece.";
    static final String CANNOT_ACCEPT = "Este ticket ya no puede aceptarse.";
    static final String INVALID_STATUS = "Estado de ticket no válido.";
    static final String CLOSE_REQUIRES_CONFIRM = "El cierre debe realizarse con la confirmación del creador.";
    static final String CANNOT_CHANGE_STATUS = "No puedes cambiar el estado de este ticket.";
    static final String MUST_BE_FINISHED_TO_CONFIRM = "El ticket debe estar \"Terminado\" para poder confirmarlo.";
    static final String ALREADY_CONFIRMED = "El ticket ya fue confirmado.";
    static final String MUST_BE_FINISHED_TO_CLOSE = "El ticket debe estar \"Terminado\" antes de cerrarse.";
    static final String NEEDS_CONFIRMATION = "El ticket no puede cerrarse hasta que el creador confirme la resolución.";
    static final String CANNOT_REOPEN = "Solo los tickets cerrados o terminados pueden reabrirse.";
    static final String ONLY_CREATOR_CONFIRMS = "Solo el creador del ticket puede confirmar la resolución.";
    static final String NOT_FOUND = "No encontrado.";

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public TicketService(
            TicketRepository ticketRepository,
            TicketHistoryRepository historyRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        this.ticketRepository = ticketRepository;
        this.historyRepository = historyRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    public TicketPage list(User viewer, TicketFilter filter, int page, int perPage) {
        int safePage = Math.max(1, page);
        int safePerPage = perPage > 0 ? perPage : 15;
        return ticketRepository.findVisible(filter, viewer, safePage, safePerPage);
    }

    @Override
    public Ticket get(Long id) {
        return ticketRepository.findById(id).orElseThrow(ResourceNotFoundException::new);
    }

    @Override
    public TicketDetails show(User viewer, Ticket ticket) {
        authorizeCanView(viewer, ticket);
        return ticketRepository.details(ticket);
    }

    @Override
    public TicketDetails create(User actor, CreateTicketCommand command) {
        Instant now = clock.instant();
        Ticket created = ticketRepository.save(new Ticket(
                null,
                actor.id(),
                command.departmentId(),
                command.categoryId(),
                null,
                command.subject(),
                command.description(),
                command.priority(),
                TicketStatus.WAITING,
                null,
                null,
                null,
                now,
                now
        ));

        record(actor, created, "created", null, null);
        notifyManagers(actor, created, now);

        return ticketRepository.details(created);
    }

    @Override
    public TicketDetails update(User actor, Ticket ticket, UpdateTicketCommand command) {
        authorizeManager(actor);

        String subject = ticket.subject();
        String description = ticket.description();
        Long categoryId = ticket.categoryId();
        Long departmentId = ticket.departmentId();
        int priority = ticket.priority();

        if (command.subject() != null && !command.subject().equals(subject)) {
            record(actor, ticket, "field_changed:subject", subject, command.subject());
            subject = command.subject();
        }
        if (command.description() != null && !command.description().equals(description)) {
            record(actor, ticket, "field_changed:description", description, command.description());
            description = command.description();
        }
        if (command.categoryId() != null && !command.categoryId().equals(categoryId)) {
            record(actor, ticket, "field_changed:category_id", String.valueOf(categoryId), String.valueOf(command.categoryId()));
            categoryId = command.categoryId();
        }
        if (command.departmentId() != null && !command.departmentId().equals(departmentId)) {
            record(actor, ticket, "field_changed:department_id", String.valueOf(departmentId), String.valueOf(command.departmentId()));
            departmentId = command.departmentId();
        }
        if (command.priority() != null && command.priority() != priority) {
            record(actor, ticket, "field_changed:priority", String.valueOf(priority), String.valueOf(command.priority()));
            priority = command.priority();
        }

        Ticket updated = new Ticket(
                ticket.id(),
                ticket.creatorId(),
                departmentId,
                categoryId,
                ticket.assignedAgentId(),
                subject,
                description,
                priority,
                ticket.status(),
                ticket.finishedAt(),
                ticket.confirmedAt(),
                ticket.closedAt(),
                ticket.createdAt(),
                clock.instant()
        );

        return ticketRepository.details(ticketRepository.save(updated));
    }

    @Override
    public TicketDetails assign(User actor, Ticket ticket, Long assignedAgentId) {
        authorizeManager(actor);

        if (ticket.isFinishedOrClosed()) {
            throw new BusinessException(CANNOT_REASSIGN, 422);
        }

        Instant now = clock.instant();
        Ticket updated;

        if (assignedAgentId == null) {
            updated = ticket;
            if (ticket.assignedAgentId() != null) {
                record(actor, ticket, "unassigned", String.valueOf(ticket.assignedAgentId()), null);
                updated = ticket.withAssignedAgent(null);

                if (ticket.isInProgress()) {
                    updated = updated.withStatus(TicketStatus.WAITING);
                    record(actor, updated, "status_changed", "in_progress", "waiting");
                }
            }
            updated = updated.withUpdatedAt(now);
        } else {
            User target = userRepository.findById(assignedAgentId)
                    .orElseThrow(ResourceNotFoundException::new);

            if (!target.isAgent() && !target.isManager()) {
                throw new BusinessException(ASSIGN_AGENT_ONLY, 422);
            }

            Long previousAgentId = ticket.assignedAgentId();
            updated = ticket.withAssignedAgent(target.id());

            if (ticket.isWaiting()) {
                updated = updated.withStatus(TicketStatus.IN_PROGRESS);
                record(actor, updated, "status_changed", "waiting", "in_progress");
            }

            record(
                    actor,
                    updated,
                    "assigned",
                    previousAgentId == null ? null : String.valueOf(previousAgentId),
                    String.valueOf(target.id())
            );
            updated = updated.withUpdatedAt(now);

            if (!target.id().equals(actor.id())) {
                notificationRepository.save(TicketNotifications.ticketAssigned(updated, target.id(), now));
            }
        }

        return ticketRepository.details(ticketRepository.save(updated));
    }

    @Override
    public TicketDetails accept(User actor, Ticket ticket) {
        if (!ticket.isAssignedTo(actor.id())) {
            throw new BusinessException(NOT_YOUR_TICKET, 403);
        }

        if (ticket.isFinishedOrClosed()) {
            throw new BusinessException(CANNOT_ACCEPT, 422);
        }

        if (ticket.isWaiting()) {
            Ticket updated = ticket
                    .withStatus(TicketStatus.IN_PROGRESS)
                    .withUpdatedAt(clock.instant());
            record(actor, updated, "accepted", "waiting", "in_progress");
            ticket = ticketRepository.save(updated);
        }

        return ticketRepository.details(ticket);
    }

    @Override
    public TicketDetails changeStatus(User actor, Ticket ticket, TicketStatus newStatus) {
        if (newStatus == null) {
            throw new BusinessException(INVALID_STATUS, 422);
        }

        if (newStatus == ticket.status()) {
            return ticketRepository.details(ticket);
        }

        if (newStatus == TicketStatus.CLOSED) {
            throw new BusinessException(CLOSE_REQUIRES_CONFIRM, 422);
        }

        boolean manager = actor.isManager();
        boolean assignedAgent = ticket.isAssignedTo(actor.id());

        if (!manager && !assignedAgent) {
            throw new BusinessException(CANNOT_CHANGE_STATUS, 403);
        }

        if (!manager && !allowedAgentTransition(ticket.status(), newStatus)) {
            throw new BusinessException(
                    "No puedes pasar el ticket de " + ticket.status().code() + " a " + newStatus.code() + ".",
                    422
            );
        }

        TicketStatus oldStatus = ticket.status();
        Instant now = clock.instant();
        Ticket updated = ticket
                .withStatus(newStatus)
                .withFinishedAt(newStatus == TicketStatus.FINISHED ? now : null)
                .withUpdatedAt(now);

        record(actor, updated, "status_changed", oldStatus.code(), newStatus.code());
        Ticket saved = ticketRepository.save(updated);

        notifyParticipants(actor, saved, oldStatus, newStatus.code(), now);

        return ticketRepository.details(saved);
    }

    @Override
    public TicketDetails confirmResolved(User actor, Ticket ticket) {
        if (!ticket.isCreatedBy(actor.id())) {
            throw new BusinessException(ONLY_CREATOR_CONFIRMS, 403);
        }

        if (!ticket.isFinished()) {
            throw new BusinessException(MUST_BE_FINISHED_TO_CONFIRM, 422);
        }

        if (ticket.confirmedAt() != null) {
            throw new BusinessException(ALREADY_CONFIRMED, 422);
        }

        Instant now = clock.instant();
        Ticket updated = ticket
                .withConfirmedAt(now)
                .withUpdatedAt(now);

        record(actor, updated, "confirmed_resolved", null, null);
        Ticket saved = ticketRepository.save(updated);

        notifyParticipants(actor, saved, TicketStatus.FINISHED, "confirmed", now);

        return ticketRepository.details(saved);
    }

    @Override
    public TicketDetails close(User actor, Ticket ticket) {
        authorizeManager(actor);

        if (!ticket.isFinished()) {
            throw new BusinessException(MUST_BE_FINISHED_TO_CLOSE, 422);
        }

        if (ticket.confirmedAt() == null) {
            throw new BusinessException(NEEDS_CONFIRMATION, 422);
        }

        Instant now = clock.instant();
        Ticket updated = ticket
                .withStatus(TicketStatus.CLOSED)
                .withClosedAt(now)
                .withUpdatedAt(now);

        record(actor, updated, "closed", "finished", "closed");
        Ticket saved = ticketRepository.save(updated);

        // El cierre siempre notifica al creador, incluso si el gerente es él mismo.
        notificationRepository.save(
                TicketNotifications.ticketStatusChanged(saved, saved.creatorId(), TicketStatus.FINISHED, "closed", now)
        );

        return ticketRepository.details(saved);
    }

    @Override
    public TicketDetails reopen(User actor, Ticket ticket) {
        authorizeManager(actor);

        if (!ticket.isFinishedOrClosed()) {
            throw new BusinessException(CANNOT_REOPEN, 422);
        }

        TicketStatus oldStatus = ticket.status();
        Instant now = clock.instant();
        Ticket updated = ticket
                .withStatus(TicketStatus.IN_PROGRESS)
                .withFinishedAt(null)
                .withConfirmedAt(null)
                .withClosedAt(null)
                .withUpdatedAt(now);

        record(actor, updated, "reopened", oldStatus.code(), "in_progress");
        Ticket saved = ticketRepository.save(updated);

        notifyParticipants(actor, saved, oldStatus, "in_progress", now);

        return ticketRepository.details(saved);
    }

    @Override
    public List<TicketHistoryEntry> history(User viewer, Ticket ticket) {
        authorizeCanView(viewer, ticket);
        return historyRepository.findByTicketId(ticket.id());
    }

    private void authorizeManager(User actor) {
        if (actor == null || !actor.isManager()) {
            throw new BusinessException(MANAGER_ONLY, 403);
        }
    }

    private void authorizeCanView(User viewer, Ticket ticket) {
        if (!canView(viewer, ticket)) {
            throw new BusinessException(NOT_FOUND, 403);
        }
    }

    private boolean canView(User viewer, Ticket ticket) {
        if (viewer == null) {
            return false;
        }
        return viewer.isManager() || ticket.isCreatedBy(viewer.id()) || ticket.isAssignedTo(viewer.id());
    }

    private static boolean allowedAgentTransition(TicketStatus from, TicketStatus to) {
        return switch (from) {
            case WAITING -> to == TicketStatus.IN_PROGRESS || to == TicketStatus.FINISHED;
            case IN_PROGRESS -> to == TicketStatus.FINISHED;
            case FINISHED -> to == TicketStatus.IN_PROGRESS;
            case CLOSED -> false;
        };
    }

    private void record(User actor, Ticket ticket, String action, String oldValue, String newValue) {
        Instant now = clock.instant();
        historyRepository.save(new TicketHistory(
                null,
                ticket.id(),
                actor.id(),
                action,
                oldValue,
                newValue,
                now,
                now
        ));
    }

    private void notifyManagers(User actor, Ticket ticket, Instant now) {
        for (User manager : userRepository.findAllByRoleOrderByName(Role.MANAGER)) {
            if (!manager.id().equals(actor.id())) {
                notificationRepository.save(TicketNotifications.ticketCreated(ticket, manager.id(), now));
            }
        }
    }

    private void notifyParticipants(
            User actor,
            Ticket ticket,
            TicketStatus oldStatus,
            String newStatus,
            Instant now
    ) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (ticket.creatorId() != null) {
            recipients.add(ticket.creatorId());
        }
        if (ticket.assignedAgentId() != null) {
            recipients.add(ticket.assignedAgentId());
        }
        recipients.remove(actor.id());

        for (Long recipientId : recipients) {
            notificationRepository.save(
                    TicketNotifications.ticketStatusChanged(ticket, recipientId, oldStatus, newStatus, now)
            );
        }
    }
}
