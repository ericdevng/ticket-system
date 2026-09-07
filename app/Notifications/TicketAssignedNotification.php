<?php

declare(strict_types=1);

namespace App\Notifications;

use App\Models\Ticket;
use Illuminate\Bus\Queueable;
use Illuminate\Contracts\Queue\ShouldQueue;
use Illuminate\Notifications\Notification;

class TicketAssignedNotification extends Notification implements ShouldQueue
{
    use Queueable; // coleable

    public function __construct(public Ticket $ticket) {} // constructor que recibe el ticket como parámetro

    public function via(object $notifiable): array {
        return ['database'];
    }

    public function toArray(object $notifiable): array
    {
        return [
            'type' => 'ticket_assigned',
            'ticket_id' => $this->ticket->id,
            'ticket' => [
                'id' => $this->ticket->id,
                'subject' => $this->ticket->subject,
                'status' => $this->ticket->status,
                'priority' => $this->ticket->priority,
            ],
            'message' => "Ticket #{$this->ticket->id} asignado a ti",
        ];
    }
}
