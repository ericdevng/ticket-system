<?php

namespace Tests\Feature;

use App\Models\User;
use Tests\ApiTestCase;

class UserManagementTest extends ApiTestCase
{
    public function test_manager_can_create_user(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $this->api('POST', '/api/v1/users', $manager, [
            'name' => 'Nuevo Agente',
            'email' => 'nuevo@example.com',
            'password' => 'secret1234',
            'role' => User::ROLE_AGENT,
            'department_id' => $this->department->id,
        ])->assertStatus(201)
            ->assertJsonPath('data.role', User::ROLE_AGENT);
    }

    public function test_employee_cannot_create_user(): void
    {
        $employee = $this->createUser();

        $this->api('POST', '/api/v1/users', $employee, [
            'name' => 'Nuevo Agente',
            'email' => 'nuevo@example.com',
            'password' => 'secret1234',
            'role' => User::ROLE_AGENT,
            'department_id' => $this->department->id,
        ])->assertStatus(403);
    }

    public function test_manager_lists_all_users(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $this->createUser(User::ROLE_AGENT);
        $this->createUser();

        $this->api('GET', '/api/v1/users', $manager)
            ->assertOk()
            ->assertJsonCount(3, 'data');
    }

    public function test_employee_only_sees_himself(): void
    {
        $this->createUser();
        $employee = $this->createUser();

        $this->api('GET', '/api/v1/users', $employee)
            ->assertOk()
            ->assertJsonCount(1, 'data');
    }

    public function test_agent_sees_agents_and_himself_but_not_managers_or_employees(): void
    {
        $this->createUser(); // employee (hidden)
        $this->createUser(User::ROLE_MANAGER); // manager (hidden)
        $this->createUser(User::ROLE_AGENT);
        $agent = $this->createUser(User::ROLE_AGENT);

        $this->api('GET', '/api/v1/users', $agent)
            ->assertOk()
            ->assertJsonCount(2, 'data');
    }

    public function test_agents_endpoint_returns_only_agents(): void
    {
        $this->createUser(User::ROLE_MANAGER);
        $this->createUser(); // employee (hidden)
        $this->createUser(User::ROLE_AGENT);
        $agent = $this->createUser(User::ROLE_AGENT);

        $this->api('GET', '/api/v1/agents', $agent)
            ->assertOk()
            ->assertJsonCount(2, 'data');
    }

    public function test_employee_cannot_view_another_user(): void
    {
        $other = $this->createUser(User::ROLE_AGENT);
        $employee = $this->createUser();

        $this->api('GET', "/api/v1/users/{$other->id}", $employee)->assertStatus(403);
    }

    public function test_manager_can_update_user_role_and_department(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $support2 = \App\Models\Department::create(['name' => 'Operaciones']);

        $this->api('PUT', "/api/v1/users/{$employee->id}", $manager, [
            'role' => User::ROLE_AGENT,
            'department_id' => $support2->id,
        ])->assertOk()
            ->assertJsonPath('data.role', User::ROLE_AGENT)
            ->assertJsonPath('data.department_id', $support2->id);
    }

    public function test_user_can_update_own_profile_but_not_own_role(): void
    {
        $employee = $this->createUser();

        $this->api('PUT', "/api/v1/users/{$employee->id}", $employee, ['name' => 'Yo Mismo'])
            ->assertOk()
            ->assertJsonPath('data.name', 'Yo Mismo');

        $this->api('PUT', "/api/v1/users/{$employee->id}", $employee, ['role' => User::ROLE_MANAGER])
            ->assertOk()
            ->assertJsonPath('data.role', User::ROLE_EMPLOYEE);
    }

    public function test_user_cannot_modify_another_user(): void
    {
        $other = $this->createUser();
        $employee = $this->createUser();

        $this->api('PUT', "/api/v1/users/{$other->id}", $employee, ['name' => 'Intromisión'])
            ->assertStatus(403);
    }

    public function test_manager_can_delete_user_without_tickets(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $target = $this->createUser();

        $this->api('DELETE', "/api/v1/users/{$target->id}", $manager)->assertOk();
        $this->assertDatabaseMissing('users', ['id' => $target->id]);
    }

    public function test_user_cannot_delete_himself(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $this->api('DELETE', "/api/v1/users/{$manager->id}", $manager)
            ->assertStatus(422)
            ->assertJsonPath('message', 'Un usuario no puede eliminarse a sí mismo.');
    }

    public function test_manager_cannot_delete_user_who_created_tickets(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $this->createTicket($employee);

        $this->api('DELETE', "/api/v1/users/{$employee->id}", $manager)->assertStatus(422);
        $this->assertDatabaseHas('users', ['id' => $employee->id]);
    }

    public function test_employee_cannot_delete_any_user(): void
    {
        $target = $this->createUser();
        $employee = $this->createUser();

        $this->api('DELETE', "/api/v1/users/{$target->id}", $employee)->assertStatus(403);
    }
}