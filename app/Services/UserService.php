<?php

declare(strict_types=1);

namespace App\Services;

use App\Exceptions\BusinessRuleException;
use App\Models\User;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Pagination\LengthAwarePaginator;

class UserService
{
    public function index(User $viewer, array $filters): LengthAwarePaginator
    {
        return User::query()
            ->when($viewer->isEmployee(), fn (Builder $q) => $q->where('id', $viewer->id))
            ->when($viewer->isAgent(), fn (Builder $q) => $q->where(fn (Builder $inner) => $inner
                ->where('role', User::ROLE_AGENT)
                ->orWhere('id', $viewer->id)))
            ->when($filters['role'] ?? null, fn (Builder $q, string $role) => $q->where('role', $role))
            ->when($filters['department_id'] ?? null, fn (Builder $q, int $dept) => $q->where('department_id', $dept))
            ->when($filters['search'] ?? null, fn (Builder $q, string $search) => $q->where(function (Builder $inner) use ($search) {
                $inner->where('name', 'ilike', "%{$search}%")
                    ->orWhere('email', 'ilike', "%{$search}%");
            }))
            ->orderBy('name')
            ->paginate($filters['per_page'] ?? 15);
    }

    public function listAgents(bool $includeManagers = false): Collection
    {
        $roles = $includeManagers
            ? [User::ROLE_AGENT, User::ROLE_MANAGER]
            : [User::ROLE_AGENT];

        return User::query()
            ->whereIn('role', $roles)
            ->orderBy('name')
            ->get(['id', 'name', 'email', 'role', 'department_id']);
    }

    public function store(User $actor, array $data): User
    {
        $this->assertCanModify($actor);

        return User::create([
            'name' => $data['name'],
            'email' => $data['email'],
            'password' => $data['password'],
            'role' => $data['role'],
            'department_id' => $data['department_id'],
        ]);
    }

    public function show(User $viewer, User $user): User
    {
        $this->assertCanView($viewer, $user);

        return $user;
    }

    public function update(User $actor, User $target, array $data): User
    {
        if ($actor->isManager()) {
            $target->fill([
                'name' => $data['name'] ?? $target->name,
                'email' => $data['email'] ?? $target->email,
                'department_id' => $data['department_id'] ?? $target->department_id,
                'role' => $data['role'] ?? $target->role,
            ]);
        } elseif ($actor->id === $target->id) {
            $target->fill([
                'name' => $data['name'] ?? $target->name,
                'email' => $data['email'] ?? $target->email,
            ]);
        } else {
            throw new BusinessRuleException('No tienes permiso para modificar este usuario.', 403);
        }

        if (! empty($data['password'])) {
            $target->password = $data['password'];
        }

        $target->save();

        return $target;
    }

    public function destroy(User $actor, User $target): void
    {
        $this->assertCanModify($actor);

        if ($actor->id === $target->id) {
            throw new BusinessRuleException('Un usuario no puede eliminarse a sí mismo.', 422);
        }

        if ($target->createdTickets()->exists()) {
            throw new BusinessRuleException('El usuario es creador de tickets y no puede eliminarse.', 422);
        }

        if ($target->assignedTickets()->exists()) {
            throw new BusinessRuleException('El usuario tiene tickets asignados y no puede eliminarse.', 422);
        }

        $target->delete();
    }

    private function assertCanModify(User $actor): void
    {
        if (! $actor->isManager()) {
            throw new BusinessRuleException('Solo el gerente puede gestionar usuarios.', 403);
        }
    }

    private function assertCanView(User $viewer, User $user): void
    {
        $allowed = $viewer->isManager()
            || $viewer->id === $user->id
            || ($viewer->isAgent() && $user->isAgent());

        if (! $allowed) {
            throw new BusinessRuleException('No tienes permiso para ver este usuario.', 403);
        }
    }
}
