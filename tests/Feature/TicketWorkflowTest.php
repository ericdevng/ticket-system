<?php

namespace Tests\Feature;

use App\Models\Ticket;
use App\Models\User;
use Tests\ApiTestCase;

class TicketWorkflowTest extends ApiTestCase
{
    public function test_full_flow_of_a_ticket_through_http(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser(User::ROLE_EMPLOYEE);

        // 1. Employee creates the ticket (any role can create).
        $created = $this->api('POST', '/api/v1/tickets', $employee, [
            'department_id' => $this->department->id,
            'category_id' => $this->category->id,
            'subject' => 'No enciende mi PC',
            'description' => 'Detalle del problema.',
            'priority' => Ticket::PRIORITY_HIGH,
        ])->assertStatus(201)->json('data');

        $ticketId = $created['id'];

        // 2. Manager assigns an agent -> in_progress.
        $this->api('POST', "/api/v1/tickets/{$ticketId}/assign", $manager, [
            'assigned_agent_id' => $agent->id,
        ])->assertOk()->assertJsonPath('data.status', Ticket::STATUS_IN_PROGRESS);

        // 3. Agent accepts and resolves.
        $this->api('POST', "/api/v1/tickets/{$ticketId}/accept", $agent)
            ->assertOk()->assertJsonPath('data.status', Ticket::STATUS_IN_PROGRESS);

        $this->api('POST', "/api/v1/tickets/{$ticketId}/status", $agent, [
            'status' => Ticket::STATUS_FINISHED,
        ])->assertOk()->assertJsonPath('data.status', Ticket::STATUS_FINISHED);

        // 4. Manager cannot close without the creator confirmation.
        $this->api('POST', "/api/v1/tickets/{$ticketId}/close", $manager)->assertStatus(422);

        // 5. Creator confirms, then manager closes.
        $confirm = $this->api('POST', "/api/v1/tickets/{$ticketId}/confirm", $employee)->assertOk()->json('data');
        $this->assertNotNull($confirm['confirmed_at']);

        $this->api('POST', "/api/v1/tickets/{$ticketId}/close", $manager)
            ->assertOk()->assertJsonPath('data.status', Ticket::STATUS_CLOSED);

        // 6. The traceability log exists with every action chronologically.
        $history = $this->api('GET', "/api/v1/tickets/{$ticketId}/history", $employee)
            ->assertOk()->json('data');

        usort($history, fn ($a, $b) => $a['id'] <=> $b['id']);

        $this->assertSame(
            ['created', 'status_changed', 'assigned', 'status_changed', 'confirmed_resolved', 'closed'],
            array_column($history, 'action'),
        );
    }

    public function test_employee_only_sees_his_own_tickets(): void
    {
        $employee = $this->createUser(User::ROLE_EMPLOYEE);
        $other = $this->createUser(User::ROLE_EMPLOYEE);
        $ticket = $this->createTicket($other);

        $this->api('GET', "/api/v1/tickets/{$ticket->id}", $employee)->assertStatus(403);

        $this->api('GET', '/api/v1/tickets', $employee)->assertOk()->assertJsonCount(0, 'data');
    }

    public function test_agent_sees_his_own_and_assigned_tickets(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $others = [
            $this->createTicket($this->createUser(), ['assigned_agent_id' => $agent->id]),
            $this->createTicket($this->createUser()),
            $this->createTicket($agent),
        ];

        // Ticket created by the agent himself and the one assigned to him.
        $this->api('GET', '/api/v1/tickets', $agent)
            ->assertOk()
            ->assertJsonCount(2, 'data');
    }

    public function test_manager_sees_all_tickets(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $this->createTicket($this->createUser());
        $this->createTicket($this->createUser());

        $this->api('GET', '/api/v1/tickets', $manager)->assertOk()->assertJsonCount(2, 'data');
    }

    public function test_ticket_list_filters_work(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();

        $this->createTicket($employee, ['subject' => 'Problema de red', 'priority' => Ticket::PRIORITY_HIGH]);
        $this->createTicket($employee, ['subject' => 'Problema de impresora', 'priority' => Ticket::PRIORITY_MEDIUM]);

        $this->api('GET', '/api/v1/tickets?search=red', $manager)
            ->assertOk()->assertJsonCount(1, 'data');

        $this->api('GET', '/api/v1/tickets?priority='.Ticket::PRIORITY_MEDIUM, $manager)
            ->assertOk()->assertJsonCount(1, 'data');

        $this->api('GET', '/api/v1/tickets?status=waiting', $manager)
            ->assertOk()->assertJsonCount(2, 'data');
    }

    // --- Edition --------------------------------------------------------

    public function test_only_manager_can_edit_ticket_information(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $agent = $this->createUser(User::ROLE_AGENT);
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id]);

        $payload = ['priority' => Ticket::PRIORITY_CRITICAL];

        $this->api('PUT', "/api/v1/tickets/{$ticket->id}", $employee, $payload)->assertStatus(403);
        $this->api('PUT', "/api/v1/tickets/{$ticket->id}", $agent, $payload)->assertStatus(403);

        $this->api('PUT', "/api/v1/tickets/{$ticket->id}", $manager, $payload)
            ->assertOk()->assertJsonPath('data.priority', Ticket::PRIORITY_CRITICAL);
    }

    public function test_manager_edit_is_traced_in_history(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['priority' => Ticket::PRIORITY_LOW]);

        $this->api('PUT', "/api/v1/tickets/{$ticket->id}", $manager, ['priority' => Ticket::PRIORITY_CRITICAL])
            ->assertOk();

        $history = $this->api('GET', "/api/v1/tickets/{$ticket->id}/history", $manager)->json('data');
        $this->assertContains('field_changed:priority', array_column($history, 'action'));
    }

    // --- Assignment -----------------------------------------------------

    public function test_employee_or_agent_cannot_assign_tickets(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $employee, ['assigned_agent_id' => $manager->id])
            ->assertStatus(403);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $agent, ['assigned_agent_id' => $manager->id])
            ->assertStatus(403);
    }

    public function test_manager_can_assign_himself(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $manager, ['assigned_agent_id' => $manager->id])
            ->assertOk()
            ->assertJsonPath('data.assigned_agent.id', $manager->id)
            ->assertJsonPath('data.status', Ticket::STATUS_IN_PROGRESS);
    }

    public function test_ticket_cannot_be_assigned_to_an_employee(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $anotherEmployee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $manager, ['assigned_agent_id' => $anotherEmployee->id])
            ->assertStatus(422);
    }

    public function test_manager_can_unassign_and_ticket_returns_to_waiting(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id, 'status' => Ticket::STATUS_IN_PROGRESS]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/assign", $manager, ['assigned_agent_id' => null])
            ->assertOk()
            ->assertJsonPath('data.assigned_agent', null)
            ->assertJsonPath('data.status', Ticket::STATUS_WAITING);
    }

    public function test_finished_or_closed_ticket_cannot_be_reassigned(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $finished = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED]);

        $this->api('POST', "/api/v1/tickets/{$finished->id}/assign", $manager, ['assigned_agent_id' => $agent->id])
            ->assertStatus(422);
    }

    // --- Agent status transitions --------------------------------------

    public function test_assigned_agent_can_move_waiting_ticket_directly_to_finished(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, ['status' => Ticket::STATUS_FINISHED])
            ->assertOk()
            ->assertJsonPath('data.status', Ticket::STATUS_FINISHED);
    }

    public function test_agent_cannot_move_ticket_back_to_waiting(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id, 'status' => Ticket::STATUS_IN_PROGRESS]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, ['status' => Ticket::STATUS_WAITING])
            ->assertStatus(422);
    }

    public function test_agent_cannot_change_status_of_ticket_not_assigned_to_him(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $otherAgent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $otherAgent->id]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, ['status' => Ticket::STATUS_IN_PROGRESS])
            ->assertStatus(403);
    }

    public function test_agent_cannot_close_a_ticket_through_status_change(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id, 'status' => Ticket::STATUS_IN_PROGRESS]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, ['status' => Ticket::STATUS_CLOSED])
            ->assertStatus(422);
    }

    public function test_employee_creator_cannot_change_status(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $employee, ['status' => Ticket::STATUS_IN_PROGRESS])
            ->assertStatus(403);
    }

    public function test_manager_has_full_transition_flexibility(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED]);

        // Manager may move a finished ticket back to waiting.
        $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $manager, ['status' => Ticket::STATUS_WAITING])
            ->assertOk()
            ->assertJsonPath('data.status', Ticket::STATUS_WAITING);
    }

    public function test_status_change_updates_finished_at(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id, 'status' => Ticket::STATUS_IN_PROGRESS]);

        $res = $this->api('POST', "/api/v1/tickets/{$ticket->id}/status", $agent, ['status' => Ticket::STATUS_FINISHED])
            ->assertOk()->json('data');

        $this->assertNotNull($res['finished_at']);
    }

    // --- Confirmation & closing ----------------------------------------

    public function test_only_the_creator_can_confirm_resolution(): void
    {
        $employee = $this->createUser();
        $agent = $this->createUser(User::ROLE_AGENT);
        $manager = $this->createUser(User::ROLE_MANAGER);
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $agent)->assertStatus(403);
        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $manager)->assertStatus(403);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $employee)->assertOk();
    }

    public function test_cannot_confirm_a_ticket_that_is_not_finished(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $employee)
            ->assertStatus(422)
            ->assertJsonPath('message', 'El ticket debe estar "Terminado" para poder confirmarlo.');
    }

    public function test_cannot_confirm_the_same_ticket_twice(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED, 'confirmed_at' => now()]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/confirm", $employee)
            ->assertStatus(422)
            ->assertJsonPath('message', 'El ticket ya fue confirmado.');
    }

    public function test_employee_cannot_close_a_ticket(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED, 'confirmed_at' => now()]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/close", $employee)->assertStatus(403);
    }

    public function test_manager_cannot_close_an_unfinished_ticket(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/close", $manager)
            ->assertStatus(422)
            ->assertJsonPath('message', 'El ticket debe estar "Terminado" antes de cerrarse.');
    }

    public function test_manager_cannot_close_without_creator_confirmation(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/close", $manager)
            ->assertStatus(422)
            ->assertJsonPath('message', 'El ticket no puede cerrarse hasta que el creador confirme la resolución.');
    }

    public function test_manager_closes_ticket_and_reopen_resets_timestamps(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_FINISHED, 'confirmed_at' => now()]);

        $closed = $this->api('POST', "/api/v1/tickets/{$ticket->id}/close", $manager)
            ->assertOk()->json('data');

        $this->assertSame(Ticket::STATUS_CLOSED, $closed['status']);
        $this->assertNotNull($closed['closed_at']);

        $reopened = $this->api('POST', "/api/v1/tickets/{$ticket->id}/reopen", $manager)
            ->assertOk()->json('data');

        $this->assertSame(Ticket::STATUS_IN_PROGRESS, $reopened['status']);
        $this->assertNull($reopened['closed_at']);
        $this->assertNull($reopened['confirmed_at']);
    }

    public function test_only_manager_can_reopen_a_ticket(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['status' => Ticket::STATUS_CLOSED]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/reopen", $employee)->assertStatus(403);
    }
}