<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Department;
use App\Models\User;
use Tests\ApiTestCase;

class CatalogManagementTest extends ApiTestCase
{
    // --- Departments ----------------------------------------------------

    public function test_any_authenticated_user_can_list_departments(): void
    {
        Department::create(['name' => 'RRHH']);
        $employee = $this->createUser();

        $this->api('GET', '/api/v1/departments', $employee)
            ->assertOk()
            ->assertJsonCount(2, 'data');
    }

    public function test_unauthorized_user_cannot_create_department(): void
    {
        $employee = $this->createUser();

        $this->api('POST', '/api/v1/departments', $employee, ['name' => 'RRHH'])
            ->assertStatus(403);
    }

    public function test_manager_can_create_department(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $this->api('POST', '/api/v1/departments', $manager, ['name' => 'RRHH'])
            ->assertStatus(201)
            ->assertJsonPath('data.name', 'RRHH');
    }

    public function test_duplicate_department_name_is_rejected(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $this->api('POST', '/api/v1/departments', $manager, ['name' => $this->department->name])
            ->assertStatus(422);
    }

    public function test_manager_can_update_department(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $this->api('PUT', "/api/v1/departments/{$this->department->id}", $manager, ['name' => 'Soporte IT'])
            ->assertOk()
            ->assertJsonPath('data.name', 'Soporte IT');
    }

    public function test_manager_cannot_delete_department_with_users(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER); // belongs to $this->department

        $this->api('DELETE', "/api/v1/departments/{$this->department->id}", $manager)
            ->assertStatus(422)
            ->assertJsonPath('message', 'El departamento tiene registros asociados y no puede eliminarse.');
    }

    public function test_manager_can_delete_empty_department(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $empty = Department::create(['name' => 'Vacio']);

        $this->api('DELETE', "/api/v1/departments/{$empty->id}", $manager)->assertOk();
        $this->assertDatabaseMissing('departments', ['id' => $empty->id]);
    }

    // --- Categories -----------------------------------------------------

    public function test_manager_can_crud_category(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);

        $created = $this->api('POST', '/api/v1/categories', $manager, ['name' => 'Redes'])
            ->assertStatus(201)->json('data');

        $this->api('GET', "/api/v1/categories/{$created['id']}", $manager)
            ->assertOk()
            ->assertJsonPath('data.name', 'Redes');

        $this->api('PUT', "/api/v1/categories/{$created['id']}", $manager, ['name' => 'Networking'])
            ->assertOk()
            ->assertJsonPath('data.name', 'Networking');

        $this->api('DELETE', "/api/v1/categories/{$created['id']}", $manager)->assertOk();
        $this->assertDatabaseMissing('categories', ['id' => $created['id']]);
    }

    public function test_agent_cannot_delete_category(): void
    {
        $agent = $this->createUser(User::ROLE_AGENT);

        $this->api('DELETE', "/api/v1/categories/{$this->category->id}", $agent)
            ->assertStatus(403);
    }

    public function test_manager_cannot_delete_category_with_tickets(): void
    {
        $manager = $this->createUser(User::ROLE_MANAGER);
        $employee = $this->createUser();
        $this->createTicket($employee, ['category_id' => $this->category->id]);

        $this->api('DELETE', "/api/v1/categories/{$this->category->id}", $manager)
            ->assertStatus(422);
    }
}