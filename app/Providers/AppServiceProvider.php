<?php

namespace App\Providers;

use App\Events\NotificationCreated;
use App\Listeners\PublishNotificationToRedis;
use App\Observers\NotificationObserver;
use Illuminate\Notifications\DatabaseNotification;
use Illuminate\Support\Facades\Event;
use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    public function register(): void
    {
        //
    }

    public function boot(): void
    {
        Event::listen(NotificationCreated::class, PublishNotificationToRedis::class);
        DatabaseNotification::observe(NotificationObserver::class);
    }
}
