<?php

namespace Tests\Feature;

use App\Models\Ticket;
use App\Models\User;
use Tests\ApiTestCase;

class AgentChangeRequestTest extends ApiTestCase
{
    private User $manager;

    private User $agent;

    private User $otherAgent;

    private Ticket $ticket;

    protected function setUp(): void
    {
        parent::setUp();

        $this->manager = $this->createUser(User::ROLE_MANAGER);
        $this->agent = $this->createUser(User::ROLE_AGENT);
        $this->otherAgent = $this->createUser(User::ROLE_AGENT);
        $creator = $this->createUser();

        $this->ticket = $this->createTicket($creator, [
            'assigned_agent_id' => $this->agent->id,
            'status' => Ticket::STATUS_IN_PROGRESS,
        ]);
    }

    private function requestPayload(int $targetId, string $reason = 'Sobrecarga de trabajo'): array
    {
        return ['requested_agent_id' => $targetId, 'reason' => $reason];
    }

    public function test_assigned_agent_can_request_a_change(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201)
            ->assertJsonPath('data.status', 'pending');
    }

    public function test_agent_that_is_not_assigned_cannot_request_a_change(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->otherAgent, $this->requestPayload($this->agent->id))
            ->assertStatus(403);
    }

    public function test_employee_cannot_request_a_change(): void
    {
        $employee = $this->createUser();

        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $employee, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(403);
    }

    public function test_cannot_request_oneself_as_target(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->agent->id))
            ->assertStatus(422)
            ->assertJsonPath('message', 'No puedes solicitarte como agente destinatario a ti mismo.');
    }

    public function test_target_agent_must_be_an_agent(): void
    {
        $employee = $this->createUser();

        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($employee->id))
            ->assertStatus(422);
    }

    public function test_duplicate_pending_request_is_rejected(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201);

        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(422);
    }

    public function test_change_request_is_not_allowed_on_finished_ticket(): void
    {
        $this->ticket->update(['status' => Ticket::STATUS_FINISHED]);

        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(422);
    }

    public function test_agent_index_lists_only_his_own_requests(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201);

        // A different agent does not see the request he did not create or receive.
        $otherCreate = $this->createUser();
        $otherTicket = $this->createTicket($otherCreate, ['assigned_agent_id' => $this->otherAgent->id]);
        $this->api('POST', "/api/v1/tickets/{$otherTicket->id}/agent-change-requests", $this->otherAgent, $this->requestPayload($this->agent->id))
            ->assertStatus(201);

        $this->api('GET', '/api/v1/agent-change-requests', $this->agent)
            ->assertOk()
            ->assertJsonCount(2, 'data'); // the one he requested + the one targeting him
    }

    public function test_manager_sees_all_requests(): void
    {
        $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201);

        $this->api('GET', '/api/v1/agent-change-requests', $this->manager)
            ->assertOk()
            ->assertJsonCount(1, 'data');
    }

    public function test_manager_approves_and_the_ticket_is_reassigned(): void
    {
        $request = $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201)->json('data');

        $this->api('POST', "/api/v1/agent-change-requests/{$request['id']}/review", $this->manager, ['action' => 'approve'])
            ->assertOk()
            ->assertJsonPath('data.status', 'approved');

        $this->assertSame($this->otherAgent->id, $this->ticket->fresh()->assigned_agent_id);
    }

    public function test_manager_rejects_and_assignment_is_unchanged(): void
    {
        $request = $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201)->json('data');

        $this->api('POST', "/api/v1/agent-change-requests/{$request['id']}/review", $this->manager, ['action' => 'reject'])
            ->assertOk()
            ->assertJsonPath('data.status', 'rejected');

        $this->assertSame($this->agent->id, $this->ticket->fresh()->assigned_agent_id);
    }

    public function test_only_manager_can_review_requests(): void
    {
        $request = $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201)->json('data');

        $this->api('POST', "/api/v1/agent-change-requests/{$request['id']}/review", $this->agent, ['action' => 'approve'])
            ->assertStatus(403);
    }

    public function test_request_cannot_be_reviewed_twice(): void
    {
        $request = $this->api('POST', "/api/v1/tickets/{$this->ticket->id}/agent-change-requests", $this->agent, $this->requestPayload($this->otherAgent->id))
            ->assertStatus(201)->json('data');

        $this->api('POST', "/api/v1/agent-change-requests/{$request['id']}/review", $this->manager, ['action' => 'approve'])
            ->assertOk();

        $this->api('POST', "/api/v1/agent-change-requests/{$request['id']}/review", $this->manager, ['action' => 'reject'])
            ->assertStatus(422);
    }
}