<?php

namespace Tests;

use App\Models\Category;
use App\Models\Department;
use App\Models\Ticket;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Testing\TestResponse;

/**
 * Base class for API feature tests. Provides a clean DB per test (PostgreSQL
 * ticketsystem_test) plus helpers to authenticate users and call the
 * JWT-protected endpoints.
 */
abstract class ApiTestCase extends TestCase
{
    use RefreshDatabase;

    protected Department $department;

    protected Category $category;

    protected function setUp(): void
    {
        parent::setUp();

        $this->department = Department::create(['name' => 'Soporte Técnico']);
        $this->category = Category::create(['name' => 'Hardware']);
    }

    protected function createUser(string $role = User::ROLE_EMPLOYEE, array $overrides = []): User
    {
        return User::factory()->create(array_merge([
            'role' => $role,
            'department_id' => $this->department->id,
        ], $overrides));
    }

    protected function createTicket(User $creator, array $overrides = []): Ticket
    {
        return Ticket::create(array_merge([
            'creator_id' => $creator->id,
            'department_id' => $this->department->id,
            'category_id' => $this->category->id,
            'subject' => 'Ticket de prueba',
            'description' => 'Descripción de prueba',
            'priority' => Ticket::PRIORITY_MEDIUM,
            'status' => Ticket::STATUS_WAITING,
        ], $overrides));
    }

    /**
     * Perform an authenticated JSON request on behalf of a user.
     * Uses actingAs() on the api guard to bypass JWT token parsing.
     */
    protected function api(string $method, string $uri, User $user, array $data = []): TestResponse
    {
        return $this->actingAs($user, 'api')
            ->json($method, $uri, $data);
    }
}
