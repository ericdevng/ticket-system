<?php

namespace Database\Seeders;

use App\Models\Department;
use App\Models\User;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;

class UserSeeder extends Seeder
{
    /**
     * Seed demo users (one of each role) plus a couple of extra agents.
     */
    public function run(): void
    {
        $support = Department::where('name', 'Soporte Técnico')->firstOrFail();
        $it = Department::where('name', 'Tecnologías de la Información')->firstOrFail();
        $hr = Department::where('name', 'Recursos Humanos')->firstOrFail();

        $users = [
            ['name' => 'Carlos Gerente', 'email' => 'gerente@example.com', 'role' => User::ROLE_MANAGER, 'department_id' => $support->id],
            ['name' => 'Ana Agente', 'email' => 'agente1@example.com', 'role' => User::ROLE_AGENT, 'department_id' => $support->id],
            ['name' => 'Luis Agente', 'email' => 'agente2@example.com', 'role' => User::ROLE_AGENT, 'department_id' => $it->id],
            ['name' => 'María Empleado', 'email' => 'empleado1@example.com', 'role' => User::ROLE_EMPLOYEE, 'department_id' => $hr->id],
        ];

        foreach ($users as $user) {
            User::updateOrCreate(
                ['email' => $user['email']],
                array_merge($user, ['password' => Hash::make('password')]),
            );
        }
    }
}
