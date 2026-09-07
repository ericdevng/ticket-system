<?php

namespace Tests\Feature;

use App\Models\Ticket;
use App\Models\User;
use App\Notifications\NewCommentNotification;
use App\Notifications\TicketAssignedNotification;
use App\Notifications\TicketCreatedNotification;
use App\Notifications\TicketStatusChangedNotification;
use Illuminate\Support\Facades\Notification;
use Tests\ApiTestCase;

/**
 * Verifica que los services despachen las notificaciones correctamente.
 * En los tests la cola es "sync", por lo que se ejecutan al instante; aquí
 * usamos Notification::fake() para capturar los envíos sin tocar el mailer.
 */
class NotificationQueueTest extends ApiTestCase
{
    public function test_ticket_creation_notifies_all_managers_except_the_creator(): void
    {
        Notification::fake();

        $manager1 = $this->createUser(User::ROLE_MANAGER);
        $manager2 = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();

        $this->api('POST', '/api/v1/tickets', $employee, [
            'department_id' => $this->department->id,
            'category_id' => $this->category->id,
            'subject' => 'PC no enciende',
            'description' => 'Al encender no muestra imagen.',
            'priority' => Ticket::PRIORITY_HIGH,
        ])->assertCreated()->assertJsonPath('data.status', Ticket::STATUS_WAITING);

        Notification::assertSentTo($manager1, TicketCreatedNotification::class);
        Notification::assertSentTo($manager2, TicketCreatedNotification::class);
        Notification::assertNotSentTo($employee, TicketCreatedNotification::class);
    }

    public function test_assignment_notifies_the_assigned_agent(): void
    {
        Notification::fake();

        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $ticket = $this->createTicket($this->createUser());

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $manager, [
            'assigned_agent_id' => $agent->id,
        ])->assertOk()->assertJsonPath('data.assigned_agent_id', $agent->id);

        Notification::assertSentTo($agent, TicketAssignedNotification::class);
    }

    public function test_manager_assigning_himself_is_not_notified(): void
    {
        Notification::fake();

        $manager = $this->createUser(User::ROLE_MANAGER);
        $ticket = $this->createTicket($this->createUser());

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $manager, [
            'assigned_agent_id' => $manager->id,
        ])->assertOk();

        Notification::assertNothingSent();
    }

    public function test_status_change_notifies_the_creator_but_not_the_actor(): void
    {
        Notification::fake();

        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id]);

        // El agente pasa el ticket a "finished": el creador debe ser notificado.
        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, [
            'status' => Ticket::STATUS_FINISHED,
        ])->assertOk();

        Notification::assertSentTo($employee, TicketStatusChangedNotification::class);
        Notification::assertNotSentTo($agent, TicketStatusChangedNotification::class);
        Notification::assertNotSentTo($manager, TicketStatusChangedNotification::class);
    }

    public function test_creator_confirmation_notifies_the_assigned_agent(): void
    {
        Notification::fake();

        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id, 'status' => Ticket::STATUS_FINISHED]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $employee)->assertOk();

        Notification::assertSentTo($agent, TicketStatusChangedNotification::class);
        Notification::assertNotSentTo($employee, TicketStatusChangedNotification::class);
    }

    public function test_close_notifies_the_creator(): void
    {
        Notification::fake();

        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, [
            'status' => Ticket::STATUS_FINISHED,
            'confirmed_at' => now(),
        ]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/close", $manager)->assertOk();

        Notification::assertSentTo($employee, TicketStatusChangedNotification::class);
        Notification::assertNotSentTo($manager, TicketStatusChangedNotification::class);
    }

    public function test_comment_notifies_creator_when_agent_comments(): void
    {
        Notification::fake();

        $employee = $this->createUser();
        $agent = $this->createUser(User::ROLE_AGENT);
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $agent, [
            'content' => 'Estoy revisando tu equipo.',
        ])->assertCreated();

        Notification::assertSentTo($employee, NewCommentNotification::class);
        Notification::assertNotSentTo($agent, NewCommentNotification::class);

        // El creador contesta: ahora el agente es notificado.
        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $employee, [
            'content' => 'Gracias, espero la actualización.',
        ])->assertCreated();

        Notification::assertSentTo($agent, NewCommentNotification::class);
    }
}