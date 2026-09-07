<?php

declare(strict_types=1);

namespace App\Notifications;

use App\Models\Comment;
use App\Models\Ticket;
use Illuminate\Bus\Queueable;
use Illuminate\Contracts\Queue\ShouldQueue;
use Illuminate\Notifications\Notification;

class NewCommentNotification extends Notification implements ShouldQueue
{
    use Queueable; // las notificaciones se enviarán en segundo plano, son coleables

    public function __construct(public Ticket $ticket, public Comment $comment,) {} // constructor que recibe el ticket y el comentario como parámetros

    public function via(object $notifiable): array { 
        return ['database'];
    }

    public function toArray(object $notifiable): array { //datos del comentario
        return [
            'type' => 'comment_added',
            'ticket_id' => $this->ticket->id,
            'comment_id' => $this->comment->id,
            'ticket' => [
                'id' => $this->ticket->id,
                'subject' => $this->ticket->subject,
                'status' => $this->ticket->status,
                'priority' => $this->ticket->priority,
            ],
            'comment' => [
                'id' => $this->comment->id,
                'content' => $this->comment->content,
                'user_name' => $this->comment->user->name,
            ],
            'message' => "{$this->comment->user->name} comentó en \"{$this->ticket->subject}\"",
        ];
    }
}
