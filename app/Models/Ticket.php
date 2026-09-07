<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

final class Ticket extends Model
{
    public const STATUS_WAITING = 'waiting';
    public const STATUS_IN_PROGRESS = 'in_progress';
    public const STATUS_FINISHED = 'finished';
    public const STATUS_CLOSED = 'closed';

    public const STATUSES = [
        self::STATUS_WAITING,
        self::STATUS_IN_PROGRESS,
        self::STATUS_FINISHED,
        self::STATUS_CLOSED,
    ];

    public const PRIORITY_LOW = 1;
    public const PRIORITY_MEDIUM = 2;
    public const PRIORITY_HIGH = 3;
    public const PRIORITY_CRITICAL = 4;

    public const PRIORITIES = [
        self::PRIORITY_LOW => 'low',
        self::PRIORITY_MEDIUM => 'medium',
        self::PRIORITY_HIGH => 'high',
        self::PRIORITY_CRITICAL => 'critical',
    ];

    protected $fillable = [
        'creator_id',
        'department_id',
        'category_id',
        'assigned_agent_id',
        'subject',
        'description',
        'priority',
        'status',
        'finished_at',
        'confirmed_at',
        'closed_at',
    ];

    protected function casts(): array {
        return [
            'finished_at' => 'datetime',
            'confirmed_at' => 'datetime',
            'closed_at' => 'datetime',
            'priority' => 'integer',
        ];
    }

    public function scopeVisibleTo(Builder $query, User $user): Builder {
        if ($user->isManager()) {
            return $query;
        }

        return $query->where(function (Builder $q) use ($user) {
            $q->where('creator_id', $user->id)
                ->orWhere('assigned_agent_id', $user->id);
        });
    }

    public function creator(): BelongsTo {
        return $this->belongsTo(User::class, 'creator_id');
    }

    public function department(): BelongsTo {
        return $this->belongsTo(Department::class);
    }

    public function category(): BelongsTo {
        return $this->belongsTo(Category::class);
    }

    public function assignedAgent(): BelongsTo {
        return $this->belongsTo(User::class, 'assigned_agent_id');
    }

    public function comments(): HasMany {
        return $this->hasMany(Comment::class);
    }

    public function history(): HasMany {
        return $this->hasMany(TicketHistory::class);
    }

    public function changeRequests(): HasMany {
        return $this->hasMany(AgentChangeRequest::class);
    }
}
