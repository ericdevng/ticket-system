<?php

declare(strict_types=1);

namespace App\Models;

use Database\Factories\UserFactory;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Foundation\Auth\User as Authenticatable;
use Illuminate\Notifications\Notifiable;
use PHPOpenSourceSaver\JWTAuth\Contracts\JWTSubject;

class User extends Authenticatable implements JWTSubject
{
    use HasFactory, Notifiable;

    public const ROLE_EMPLOYEE = 'employee';
    public const ROLE_AGENT = 'agent';
    public const ROLE_MANAGER = 'manager';

    public const ROLES = [
        self::ROLE_EMPLOYEE,
        self::ROLE_AGENT,
        self::ROLE_MANAGER,
    ];

    protected $fillable = [
        'name',
        'email',
        'password',
        'role',
        'department_id',
    ];

    protected $hidden = [
        'password',
        'remember_token',
    ];

    protected function casts(): array {
        return [
            'email_verified_at' => 'datetime',
            'password' => 'hashed',
        ];
    }

    public function getJWTIdentifier(): mixed {
        return $this->getKey();
    }

    public function getJWTCustomClaims(): array {
        return [];
    }

    public function isEmployee(): bool {
        return $this->role === self::ROLE_EMPLOYEE;
    }

    public function isAgent(): bool {
        return $this->role === self::ROLE_AGENT;
    }

    public function isManager(): bool {
        return $this->role === self::ROLE_MANAGER;
    }

    public function department(): BelongsTo {
        return $this->belongsTo(Department::class);
    }

    public function createdTickets(): HasMany {
        return $this->hasMany(Ticket::class, 'creator_id');
    }

    public function assignedTickets(): HasMany {
        return $this->hasMany(Ticket::class, 'assigned_agent_id');
    }

    public function comments(): HasMany{
        return $this->hasMany(Comment::class);
    }

    public function ticketHistory(): HasMany {
        return $this->hasMany(TicketHistory::class);
    }

    public function changeRequestsMade(): HasMany{
        return $this->hasMany(AgentChangeRequest::class, 'requested_by');
    }

    public function requestedAgentChangeRequests(): HasMany{
        return $this->hasMany(AgentChangeRequest::class, 'requested_agent_id');
    }

    public function reviewedChangeRequests(): HasMany{
        return $this->hasMany(AgentChangeRequest::class, 'reviewed_by');
    }
}
