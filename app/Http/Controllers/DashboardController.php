<?php

namespace App\Http\Controllers;

use App\Models\Ticket;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class DashboardController extends Controller
{
    public function stats(Request $request): JsonResponse {
        $user = $request->user();

        $base = Ticket::query()->visibleTo($user);

        $statusCounts = (clone $base)
            ->selectRaw('status, count(*) as count')
            ->groupBy('status')
            ->pluck('count', 'status')
            ->toArray();

        $stats = [
            'total'       => (clone $base)->count(),
            'waiting'     => $statusCounts[Ticket::STATUS_WAITING] ?? 0,
            'in_progress' => $statusCounts[Ticket::STATUS_IN_PROGRESS] ?? 0,
            'finished'    => $statusCounts[Ticket::STATUS_FINISHED] ?? 0,
            'closed'      => $statusCounts[Ticket::STATUS_CLOSED] ?? 0,
        ];

        $recent = Ticket::query()->visibleTo($user)->with([
                'creator:id,name',
                'department:id,name',
                'category:id,name',
                'assignedAgent:id,name',
            ])->orderByDesc('created_at')->limit(5)->get();

        return ApiResponse::success(array_merge($stats, ['recent' => $recent]));
    }
}
