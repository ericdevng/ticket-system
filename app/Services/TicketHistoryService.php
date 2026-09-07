<?php

declare(strict_types=1);

namespace App\Services;

use App\Models\Ticket;
use App\Models\TicketHistory;
use App\Models\User;
use Illuminate\Database\Eloquent\Collection;

class TicketHistoryService
{
    public function record(User $user, Ticket $ticket, string $action, ?string $oldValue = null, ?string $newValue = null): TicketHistory
    {
        return TicketHistory::create([
            'ticket_id' => $ticket->id,
            'user_id' => $user->id,
            'action' => $action,
            'old_value' => $oldValue,
            'new_value' => $newValue,
        ]);
    }

    /**
     * @return Collection<int, TicketHistory>
     */
    public function forTicket(Ticket $ticket): Collection
    {
        return $ticket->history()
            ->with('user:id,name,email,role')
            ->orderByDesc('created_at')
            ->get();
    }
}
