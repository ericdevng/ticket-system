<?php

namespace App\Services;

use App\Exceptions\BusinessRuleException;
use App\Models\Comment;
use App\Models\Ticket;
use App\Models\User;
use App\Notifications\NewCommentNotification;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\Notification;

class CommentService
{
    public function __construct(
        protected TicketService $tickets,
        protected TicketHistoryService $history,
    ) {}

    /**
     * @return Collection<int, Comment>
     */
    public function index(User $user, Ticket $ticket): Collection
    {
        $this->tickets->authorizeCanView($user, $ticket);

        return $ticket->comments()
            ->with('user:id,name,email,role')
            ->orderByDesc('created_at')
            ->get();
    }

    public function create(User $user, Ticket $ticket, string $content): Comment
    {
        $allowed = $user->isManager()
            || $user->id === $ticket->creator_id
            || $ticket->assigned_agent_id === $user->id;

        if (! $allowed) {
            throw new BusinessRuleException('No tienes permiso para comentar en este ticket.', 403);
        }

        $comment = Comment::create([
            'ticket_id' => $ticket->id,
            'user_id' => $user->id,
            'content' => $content,
        ]);

        $this->history->record($user, $ticket, 'commented', null, $content);

        $recipients = $this->tickets->ticketParticipants($ticket)
            ->reject(fn (User $u) => $u->id === $user->id);

        if ($recipients->isNotEmpty()) {
            Notification::send($recipients, new NewCommentNotification($ticket, $comment));
        }

        return $comment->load('user:id,name,email,role');
    }
}
