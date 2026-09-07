<?php

namespace App\Services;

use App\Exceptions\BusinessRuleException;
use App\Notifications\TicketAssignedNotification;
use App\Notifications\TicketCreatedNotification;
use App\Notifications\TicketStatusChangedNotification;
use App\Models\Ticket;
use App\Models\User;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Notifications\Notification;
use Illuminate\Pagination\LengthAwarePaginator;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\Notification as NotificationFacade;

class TicketService
{
    public function __construct(protected TicketHistoryService $history) {}

    public function index(User $user, array $filters): LengthAwarePaginator
    {
        return Ticket::query()
            ->visibleTo($user)
            ->with(['creator:id,name,email,role', 'department:id,name', 'category:id,name', 'assignedAgent:id,name'])
            ->when($filters['status'] ?? null, fn (Builder $q, string $status) => $q->where('status', $status))
            ->when($filters['priority'] ?? null, fn (Builder $q, int $priority) => $q->where('priority', $priority))
            ->when($filters['department_id'] ?? null, fn (Builder $q, int $id) => $q->where('department_id', $id))
            ->when($filters['category_id'] ?? null, fn (Builder $q, int $id) => $q->where('category_id', $id))
            ->when($filters['assigned_agent_id'] ?? null, fn (Builder $q, int $id) => $q->where('assigned_agent_id', $id))
            ->when($filters['search'] ?? null, function (Builder $q, string $search) {
                $q->where(fn (Builder $inner) => $inner
                    ->where('subject', 'ilike', "%{$search}%")
                    ->orWhere('description', 'ilike', "%{$search}%"));
            })
            ->orderByDesc('created_at')
            ->paginate($filters['per_page'] ?? 15);
    }

    public function create(User $creator, array $data): Ticket
    {
        $ticket = Ticket::create([
            'creator_id' => $creator->id,
            'department_id' => $data['department_id'],
            'category_id' => $data['category_id'],
            'subject' => $data['subject'],
            'description' => $data['description'],
            'priority' => $data['priority'] ?? Ticket::PRIORITY_LOW,
            'status' => Ticket::STATUS_WAITING,
        ]);

        $this->history->record($creator, $ticket, 'created');

        $this->notifyManagers($creator, new TicketCreatedNotification($ticket));

        return $this->loadRelations($ticket);
    }

    public function show(User $user, Ticket $ticket): Ticket
    {
        $this->authorizeCanView($user, $ticket);

        return $this->loadRelations($ticket->loadCount('comments'));
    }

    public function update(User $user, Ticket $ticket, array $data): Ticket
    {
        $this->authorizeManager($user);

        $trackedFields = ['subject', 'description', 'category_id', 'department_id', 'priority'];

        foreach ($trackedFields as $field) {
            if (! array_key_exists($field, $data)) {
                continue;
            }

            $old = (string) $ticket->{$field};
            $new = (string) $data[$field];

            if ($old !== $new) {
                $this->history->record($user, $ticket, "field_changed:{$field}", $old, $new);
                $ticket->{$field} = $data[$field];
            }
        }

        $ticket->save();

        return $this->loadRelations($ticket);
    }

    public function assign(User $user, Ticket $ticket, ?int $agentId): Ticket
    {
        $this->authorizeManager($user);

        if (in_array($ticket->status, [Ticket::STATUS_FINISHED, Ticket::STATUS_CLOSED], true)) {
            throw new BusinessRuleException('Un ticket terminado o cerrado no puede reasignarse.', 422);
        }

        if ($agentId === null) {
            if ($ticket->assigned_agent_id !== null) {
                $this->history->record($user, $ticket, 'unassigned', (string) $ticket->assigned_agent_id, null);
                $ticket->assigned_agent_id = null;

                if ($ticket->status === Ticket::STATUS_IN_PROGRESS) {
                    $ticket->status = Ticket::STATUS_WAITING;
                    $this->history->record($user, $ticket, 'status_changed', Ticket::STATUS_IN_PROGRESS, Ticket::STATUS_WAITING);
                }
            }
        } else {
            $target = User::findOrFail($agentId);

            if (! in_array($target->role, [User::ROLE_AGENT, User::ROLE_MANAGER], true)) {
                throw new BusinessRuleException('El ticket solo puede asignarse a un agente.', 422);
            }

            $old = $ticket->assigned_agent_id;
            $ticket->assigned_agent_id = $target->id;

            if ($ticket->status === Ticket::STATUS_WAITING) {
                $ticket->status = Ticket::STATUS_IN_PROGRESS;
                $this->history->record($user, $ticket, 'status_changed', Ticket::STATUS_WAITING, Ticket::STATUS_IN_PROGRESS);
            }

            $this->history->record($user, $ticket, 'assigned', $old === null ? null : (string) $old, (string) $target->id);

            if ($target->id !== $user->id) {
                NotificationFacade::send($target, new TicketAssignedNotification($ticket));
            }
        }

        $ticket->save();

        return $this->loadRelations($ticket);
    }

    public function accept(User $user, Ticket $ticket): Ticket
    {
        if ($ticket->assigned_agent_id !== $user->id) {
            throw new BusinessRuleException('Este ticket no te pertenece.', 403);
        }

        if (in_array($ticket->status, [Ticket::STATUS_FINISHED, Ticket::STATUS_CLOSED], true)) {
            throw new BusinessRuleException('Este ticket ya no puede aceptarse.', 422);
        }

        if ($ticket->status === Ticket::STATUS_WAITING) {
            $ticket->status = Ticket::STATUS_IN_PROGRESS;
            $this->history->record($user, $ticket, 'accepted', Ticket::STATUS_WAITING, Ticket::STATUS_IN_PROGRESS);
            $ticket->save();
        }

        return $this->loadRelations($ticket);
    }

    public function changeStatus(User $user, Ticket $ticket, string $newStatus): Ticket
    {
        if (! in_array($newStatus, Ticket::STATUSES, true)) {
            throw new BusinessRuleException('Estado de ticket no válido.', 422);
        }

        if ($newStatus === $ticket->status) {
            return $this->loadRelations($ticket);
        }

        if ($newStatus === Ticket::STATUS_CLOSED) {
            throw new BusinessRuleException('El cierre debe realizarse con la confirmación del creador.', 422);
        }

        $isManager = $user->isManager();
        $isAssignedAgent = $ticket->assigned_agent_id === $user->id;

        if (! $isManager && ! $isAssignedAgent) {
            throw new BusinessRuleException('No puedes cambiar el estado de este ticket.', 403);
        }

        if (! $isManager && ! $this->allowedAgentTransition($ticket->status, $newStatus)) {
            throw new BusinessRuleException("No puedes pasar el ticket de {$ticket->status} a {$newStatus}.", 422);
        }

        $old = $ticket->status;
        $ticket->status = $newStatus;
        $ticket->finished_at = $newStatus === Ticket::STATUS_FINISHED ? now() : null;

        $this->history->record($user, $ticket, 'status_changed', $old, $newStatus);
        $ticket->save();

        $this->notifyParticipants($user, $ticket, new TicketStatusChangedNotification($ticket, $old, $newStatus));

        return $this->loadRelations($ticket);
    }

    public function confirmResolved(User $user, Ticket $ticket): Ticket
    {
        if ($ticket->creator_id !== $user->id) {
            throw new BusinessRuleException('Solo el creador del ticket puede confirmar la resolución.', 403);
        }

        if ($ticket->status !== Ticket::STATUS_FINISHED) {
            throw new BusinessRuleException('El ticket debe estar "Terminado" para poder confirmarlo.', 422);
        }

        if ($ticket->confirmed_at !== null) {
            throw new BusinessRuleException('El ticket ya fue confirmado.', 422);
        }

        $ticket->confirmed_at = now();
        $this->history->record($user, $ticket, 'confirmed_resolved');
        $ticket->save();

        $this->notifyParticipants($user, $ticket, new TicketStatusChangedNotification($ticket, Ticket::STATUS_FINISHED, 'confirmed'));

        return $this->loadRelations($ticket);
    }

    public function close(User $user, Ticket $ticket): Ticket
    {
        $this->authorizeManager($user);

        if ($ticket->status !== Ticket::STATUS_FINISHED) {
            throw new BusinessRuleException('El ticket debe estar "Terminado" antes de cerrarse.', 422);
        }

        if ($ticket->confirmed_at === null) {
            throw new BusinessRuleException('El ticket no puede cerrarse hasta que el creador confirme la resolución.', 422);
        }

        $ticket->status = Ticket::STATUS_CLOSED;
        $ticket->closed_at = now();
        $this->history->record($user, $ticket, 'closed', Ticket::STATUS_FINISHED, Ticket::STATUS_CLOSED);
        $ticket->save();

        NotificationFacade::send($ticket->creator, new TicketStatusChangedNotification($ticket, Ticket::STATUS_FINISHED, Ticket::STATUS_CLOSED));

        return $this->loadRelations($ticket);
    }

    public function reopen(User $user, Ticket $ticket): Ticket
    {
        $this->authorizeManager($user);

        if (! in_array($ticket->status, [Ticket::STATUS_CLOSED, Ticket::STATUS_FINISHED], true)) {
            throw new BusinessRuleException('Solo los tickets cerrados o terminados pueden reabrirse.', 422);
        }

        $oldStatus = $ticket->status;
        $ticket->status = Ticket::STATUS_IN_PROGRESS;
        $ticket->closed_at = null;
        $ticket->confirmed_at = null;
        $ticket->finished_at = null;
        $this->history->record($user, $ticket, 'reopened', $oldStatus, Ticket::STATUS_IN_PROGRESS);
        $ticket->save();

        $this->notifyParticipants($user, $ticket, new TicketStatusChangedNotification($ticket, $oldStatus, Ticket::STATUS_IN_PROGRESS));

        return $this->loadRelations($ticket);
    }

    public function canView(User $user, Ticket $ticket): bool
    {
        if ($user->isManager()) {
            return true;
        }

        return $user->id === $ticket->creator_id || $ticket->assigned_agent_id === $user->id;
    }

    public function authorizeCanView(User $user, Ticket $ticket): void
    {
        if (! $this->canView($user, $ticket)) {
            throw new BusinessRuleException('No encontrado.', 403);
        }
    }

    public function ticketParticipants(Ticket $ticket): Collection
    {
        return collect([$ticket->creator, $ticket->assignedAgent])
            ->filter()
            ->unique('id');
    }

    private function allowedAgentTransition(string $from, string $to): bool
    {
        return match (true) {
            $from === Ticket::STATUS_WAITING && in_array($to, [Ticket::STATUS_IN_PROGRESS, Ticket::STATUS_FINISHED], true) => true,
            $from === Ticket::STATUS_IN_PROGRESS && $to === Ticket::STATUS_FINISHED => true,
            $from === Ticket::STATUS_FINISHED && $to === Ticket::STATUS_IN_PROGRESS => true,
            default => false,
        };
    }

    private function authorizeManager(User $user): void
    {
        if (! $user->isManager()) {
            throw new BusinessRuleException('Solo el gerente puede realizar esta acción.', 403);
        }
    }

    private function loadRelations(Ticket $ticket): Ticket
    {
        return $ticket->load([
            'creator:id,name,email,role',
            'department:id,name',
            'category:id,name',
            'assignedAgent:id,name,email,role',
        ])->loadCount('comments');
    }

    private function notifyManagers(User $actor, Notification $notification): void
    {
        NotificationFacade::send(
            User::where('role', User::ROLE_MANAGER)->whereKeyNot($actor->getKey())->get(),
            $notification,
        );
    }

    private function notifyParticipants(User $actor, Ticket $ticket, Notification $notification): void
    {
        $participants = $this->ticketParticipants($ticket)
            ->reject(fn (User $u) => $u->id === $actor->id);

        if ($participants->isNotEmpty()) {
            NotificationFacade::send($participants, $notification);
        }
    }
}
