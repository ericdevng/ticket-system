<?php

declare(strict_types=1);

namespace App\Listeners;

use App\Events\NotificationCreated;
use Illuminate\Support\Facades\Redis;

class PublishNotificationToRedis
{
    public function handle(NotificationCreated $event): void
    {
        $channel = "user.{$event->userId}";

        Redis::publish($channel, json_encode([ // aqui se declara todo para mostrar la notificacion
            'event' => 'notification',
            'data' => $event->notification,
        ]));
    }
}
