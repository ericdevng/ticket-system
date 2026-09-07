<?php

declare(strict_types=1);

namespace App\Services;

use App\Exceptions\BusinessRuleException;
use App\Models\AgentChangeRequest;
use App\Models\Ticket;
use App\Models\User;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Pagination\LengthAwarePaginator;

class AgentChangeRequestService
{
    public function __construct(
        protected TicketService $tickets,
        protected TicketHistoryService $history,
    ) {}

    public function create(User $user, Ticket $ticket, int $requestedAgentId, string $reason): AgentChangeRequest
    {
        if ($ticket->assigned_agent_id !== $user->id) {
            throw new BusinessRuleException('Solo el agente asignado al ticket puede solicitar un cambio de agente.', 403);
        }

        if (in_array($ticket->status, [Ticket::STATUS_FINISHED, Ticket::STATUS_CLOSED], true)) {
            throw new BusinessRuleException('Un ticket terminado o cerrado no admite cambio de agente.', 422);
        }

        if ($requestedAgentId === $user->id) {
            throw new BusinessRuleException('No puedes solicitarte como agente destinatario a ti mismo.', 422);
        }

        $target = User::findOrFail($requestedAgentId);

        if (! $target->isAgent()) {
            throw new BusinessRuleException('El destinatario debe ser un agente.', 422);
        }

        if ($ticket->assigned_agent_id === $target->id) {
            throw new BusinessRuleException('El agente solicitado ya está asignado a este ticket.', 422);
        }

        $duplicate = AgentChangeRequest::query()
            ->where('ticket_id', $ticket->id)
            ->where('requested_agent_id', $target->id)
            ->where('status', AgentChangeRequest::STATUS_PENDING)
            ->exists();

        if ($duplicate) {
            throw new BusinessRuleException('Ya existe una solicitud pendiente para el mismo agente.', 422);
        }

        $request = AgentChangeRequest::create([
            'ticket_id' => $ticket->id,
            'requested_by' => $user->id,
            'requested_agent_id' => $target->id,
            'reason' => $reason,
            'status' => AgentChangeRequest::STATUS_PENDING,
        ]);

        $this->history->record($user, $ticket, 'agent_change_requested', null, (string) $target->id);

        return $request->load(['ticket:id,subject,status', 'requestedAgent:id,name,email', 'requestedBy:id,name,email']);
    }

    public function index(User $user, array $filters): LengthAwarePaginator
    {
        return AgentChangeRequest::query()
            ->when($user->isAgent(), fn (Builder $q) => $q->where(fn (Builder $inner) => $inner
                ->where('requested_by', $user->id)
                ->orWhere('requested_agent_id', $user->id)))
            ->when($filters['status'] ?? null, fn (Builder $q, string $status) => $q->where('status', $status))
            ->with(['ticket:id,subject,status', 'requestedAgent:id,name,email', 'requestedBy:id,name,email', 'reviewedBy:id,name'])
            ->orderByDesc('created_at')
            ->paginate($filters['per_page'] ?? 15);
    }

    public function review(User $manager, AgentChangeRequest $request, bool $approve): AgentChangeRequest
    {
        if (! $manager->isManager()) {
            throw new BusinessRuleException('Solo el gerente puede revisar solicitudes de cambio de agente.', 403);
        }

        if ($request->status !== AgentChangeRequest::STATUS_PENDING) {
            throw new BusinessRuleException('La solicitud ya fue revisada.', 422);
        }

        $request->status = $approve ? AgentChangeRequest::STATUS_APPROVED : AgentChangeRequest::STATUS_REJECTED;
        $request->reviewed_by = $manager->id;
        $request->reviewed_at = now();
        $request->save();

        $ticket = $request->ticket;
        $oldAgentId = $ticket->assigned_agent_id;

        if ($approve) {
            $this->tickets->assign($manager, $ticket, $request->requested_agent_id);
        }

        $this->history->record(
            $manager,
            $ticket,
            $approve ? 'agent_change_approved' : 'agent_change_rejected',
            $approve ? (string) $oldAgentId : null,
            $approve ? (string) $request->requested_agent_id : null,
        );

        return $request->load(['ticket:id,subject,status,assigned_agent_id', 'requestedAgent:id,name,email', 'requestedBy:id,name,email', 'reviewedBy:id,name']);
    }
}
