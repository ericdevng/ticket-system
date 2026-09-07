<?php

declare(strict_types=1);

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

final class AgentChangeRequest extends Model
{
    public const STATUS_PENDING = 'pending';
    public const STATUS_APPROVED = 'approved';
    public const STATUS_REJECTED = 'rejected';

    public const STATUSES = [
        self::STATUS_PENDING,
        self::STATUS_APPROVED,
        self::STATUS_REJECTED,
    ];

    protected $fillable = [
        'ticket_id',
        'requested_by',
        'requested_agent_id',
        'reason',
        'status',
        'reviewed_by',
        'reviewed_at',
    ];

    protected function casts(): array {
        return [
            'reviewed_at' => 'datetime',
        ];
    }

    public function ticket(): BelongsTo {
        return $this->belongsTo(Ticket::class);
    }

    public function requestedBy(): BelongsTo {
        return $this->belongsTo(User::class, 'requested_by');
    }

    public function requestedAgent(): BelongsTo {
        return $this->belongsTo(User::class, 'requested_agent_id');
    }

    public function reviewedBy(): BelongsTo {
        return $this->belongsTo(User::class, 'reviewed_by');
    }
}
