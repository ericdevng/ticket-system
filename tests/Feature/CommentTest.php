<?php

namespace Tests\Feature;

use App\Models\User;
use Tests\ApiTestCase;

class CommentTest extends ApiTestCase
{
    public function test_creator_can_comment_on_own_ticket(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $employee, ['content' => 'Necesito ayuda'])
            ->assertStatus(201)
            ->assertJsonPath('data.content', 'Necesito ayuda');
    }

    public function test_assigned_agent_can_comment(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agent->id]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $agent, ['content' => 'Lo reviso'])
            ->assertStatus(201);
    }

    public function test_manager_can_comment_any_ticket(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $manager, ['content' => 'Nota del gerente'])
            ->assertStatus(201);
    }

    public function test_unrelated_employee_cannot_comment(): void
    {
        $owner = $this->createUser();
        $other = $this->createUser();
        $ticket = $this->createTicket($owner);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $other, ['content' => 'Intromisión'])
            ->assertStatus(403);
    }

    public function test_agent_that_is_not_assigned_cannot_comment(): void
    {
        $agentA = $this->createUser(User::ROLE_AGENT);
        $agentB = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee, ['assigned_agent_id' => $agentA->id]);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $agentB, ['content' => 'Intromisión'])
            ->assertStatus(403);
    }

    public function test_comments_endpoint_is_scoped_by_visibility(): void
    {
        $owner = $this->createUser();
        $other = $this->createUser();
        $ticket = $this->createTicket($owner);
        $ticket->comments()->create(['user_id' => $owner->id, 'content' => 'Primer comentario']);

        $this->api('GET', "/api/v1/tickets/{$ticket->id}/comments", $owner)
            ->assertOk()
            ->assertJsonCount(1, 'data');

        $this->api('GET', "/api/v1/tickets/{$ticket->id}/comments", $other)->assertStatus(403);
    }

    public function test_comment_is_traced_in_history(): void
    {
        $employee = $this->createUser();
        $ticket = $this->createTicket($employee);

        $this->api('POST', "/api/v1/tickets/{$ticket->id}/comments", $employee, ['content' => 'Comentario'])
            ->assertStatus(201);

        $history = $this->api('GET', "/api/v1/tickets/{$ticket->id}/history", $employee)->json('data');

        $this->assertContains('commented', array_column($history, 'action'));
    }
}