<?php

namespace Tests\Feature;

use App\Models\User;
use Tests\ApiTestCase;
use PHPOpenSourceSaver\JWTAuth\Facades\JWTAuth;

class AuthTest extends ApiTestCase
{
    public function test_protected_endpoints_reject_unauthenticated_requests(): void
    {
        $this->getJson('/api/v1/auth/me')->assertStatus(401);
        $this->getJson('/api/v1/tickets')->assertStatus(401);
        $this->postJson('/api/v1/tickets')->assertStatus(401);
        $this->getJson('/api/v1/departments')->assertStatus(401);
    }

    public function test_register_creates_user_and_returns_token(): void
    {
        $response = $this->postJson('/api/v1/auth/register', [
            'name' => 'Nuevo Empleado',
            'email' => 'nuevo@example.com',
            'password' => 'secret1234',
            'password_confirmation' => 'secret1234',
            'department_id' => $this->department->id,
        ])->assertStatus(201);

        $this->assertSame('nuevo@example.com', $response->json('data.user.email'));
        $this->assertSame(User::ROLE_EMPLOYEE, $response->json('data.user.role'));
        $this->assertNotEmpty($response->json('data.token'));
        $this->assertDatabaseHas('users', ['email' => 'nuevo@example.com']);
    }

    public function test_register_rejects_invalid_department(): void
    {
        $this->postJson('/api/v1/auth/register', [
            'name' => 'Nuevo Empleado',
            'email' => 'nuevo@example.com',
            'password' => 'secret1234',
            'password_confirmation' => 'secret1234',
            'department_id' => 9999,
        ])->assertStatus(422);
    }

    public function test_register_rejects_duplicate_email(): void
    {
        $existing = $this->createUser();

        $this->postJson('/api/v1/auth/register', [
            'name' => 'Nuevo Empleado',
            'email' => $existing->email,
            'password' => 'secret1234',
            'password_confirmation' => 'secret1234',
            'department_id' => $this->department->id,
        ])->assertStatus(422);
    }

    public function test_login_returns_user_data_and_token(): void
    {
        $user = $this->createUser();

        $response = $this->postJson('/api/v1/auth/login', [
            'email' => $user->email,
            'password' => 'password',
        ])->assertOk();

        $this->assertNotEmpty($response->json('data.token'));
        $this->assertSame($user->email, $response->json('data.user.email'));
    }

    public function test_login_rejects_invalid_credentials(): void
    {
        $this->postJson('/api/v1/auth/login', [
            'email' => 'nobody@example.com',
            'password' => 'wrong-password',
        ])->assertStatus(422);
    }

    public function test_me_returns_the_authenticated_user(): void
    {
        $user = $this->createUser();

        $this->api('GET', '/api/v1/auth/me', $user)
            ->assertOk()
            ->assertJsonPath('data.id', $user->id)
            ->assertJsonPath('data.email', $user->email);
    }

    public function test_logout_invalidates_the_token(): void
    {
        $user = $this->createUser();

        $token = JWTAuth::fromUser($user);

        $this->withHeaders(['Authorization' => "Bearer {$token}"])
            ->postJson('/api/v1/auth/logout')
            ->assertOk();

        // Token is invalidated — /me should return 401
        $this->withHeaders(['Authorization' => "Bearer {$token}"])
            ->getJson('/api/v1/auth/me')
            ->assertStatus(401);
    }

    public function test_refresh_returns_new_token(): void
    {
        $user = $this->createUser();

        $token = JWTAuth::fromUser($user);

        $response = $this->withHeaders(['Authorization' => "Bearer {$token}"])
            ->postJson('/api/v1/auth/refresh')
            ->assertOk();

        $this->assertNotEmpty($response->json('data.token'));
        $this->assertNotSame($token, $response->json('data.token'));
    }
}
