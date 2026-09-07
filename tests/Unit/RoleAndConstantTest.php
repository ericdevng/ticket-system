<?php

namespace Tests\Unit;

use App\Models\Ticket;
use App\Models\User;
use PHPUnit\Framework\TestCase;

class RoleAndConstantTest extends TestCase
{
    public function test_user_role_helpers(): void
    {
        $manager = (new User)->forceFill(['role' => User::ROLE_MANAGER]);
        $agent = (new User)->forceFill(['role' => User::ROLE_AGENT]);
        $employee = (new User)->forceFill(['role' => User::ROLE_EMPLOYEE]);

        $this->assertTrue($manager->isManager());
        $this->assertFalse($manager->isAgent());
        $this->assertFalse($manager->isEmployee());

        $this->assertTrue($agent->isAgent());
        $this->assertFalse($agent->isManager());

        $this->assertTrue($employee->isEmployee());
        $this->assertFalse($employee->isManager());
    }

    public function test_ticket_status_and_priority_constants(): void
    {
        $this->assertSame(
            ['waiting', 'in_progress', 'finished', 'closed'],
            Ticket::STATUSES,
        );

        $this->assertSame('critical', Ticket::PRIORITIES[Ticket::PRIORITY_CRITICAL]);
        $this->assertSame('high', Ticket::PRIORITIES[Ticket::PRIORITY_HIGH]);
        $this->assertSame('medium', Ticket::PRIORITIES[Ticket::PRIORITY_MEDIUM]);
        $this->assertSame('low', Ticket::PRIORITIES[Ticket::PRIORITY_LOW]);
    }

    public function test_agent_change_request_status_constants(): void
    {
        $this->assertSame(['pending', 'approved', 'rejected'], \App\Models\AgentChangeRequest::STATUSES);
    }
}