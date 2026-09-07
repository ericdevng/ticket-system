<?php

declare(strict_types=1);

namespace App\Observers;

use App\Events\NotificationCreated;
use Illuminate\Notifications\DatabaseNotification;

class NotificationObserver
{
    public function created(DatabaseNotification $notification): void // esta funcion se ejecuta cuando se crea una nueva notificación en la base de datos
    {
        event(new NotificationCreated(
            userId: $notification->notifiable_id,
            notification: $notification->toArray(),
        ));
    }
}
