<?php

use App\Http\Controllers\AgentChangeRequestController;
use App\Http\Controllers\AuthController;
use App\Http\Controllers\CategoryController;
use App\Http\Controllers\CommentController;
use App\Http\Controllers\DashboardController;
use App\Http\Controllers\DepartmentController;
use App\Http\Controllers\NotificationController;
use App\Http\Controllers\StreamController;
use App\Http\Controllers\TicketController;
use App\Http\Controllers\UserController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1')->group(function (): void {
    // endpoints publicos
    Route::post('auth/register', [AuthController::class, 'register']);
    Route::post('auth/login', [AuthController::class, 'login']);
    Route::get('departments/list', [DepartmentController::class, 'index'])->name('departments.list');

    // endpoints con jwt
    Route::middleware('auth:api')->group(function (): void {
        Route::post('auth/logout', [AuthController::class, 'logout']);
        Route::post('auth/refresh', [AuthController::class, 'refresh']);
        Route::get('auth/me', [AuthController::class, 'me']);

        Route::get('dashboard/stats', [DashboardController::class, 'stats']);

        Route::apiResource('departments', DepartmentController::class);
        Route::apiResource('categories', CategoryController::class);

        Route::get('agents', [UserController::class, 'agents'])->name('agents.index');
        Route::apiResource('users', UserController::class);

        Route::apiResource('tickets', TicketController::class)->except(['destroy']);
        Route::get('tickets/{ticket}/history', [TicketController::class, 'history']);
        Route::post('tickets/{ticket}/assign', [TicketController::class, 'assign']);
        Route::post('tickets/{ticket}/accept', [TicketController::class, 'accept']);
        Route::post('tickets/{ticket}/status', [TicketController::class, 'changeStatus']);
        Route::post('tickets/{ticket}/confirm', [TicketController::class, 'confirmResolved']);
        Route::post('tickets/{ticket}/close', [TicketController::class, 'close']);
        Route::post('tickets/{ticket}/reopen', [TicketController::class, 'reopen']);

        Route::get('tickets/{ticket}/comments', [CommentController::class, 'index']);
        Route::post('tickets/{ticket}/comments', [CommentController::class, 'store']);

        Route::post('tickets/{ticket}/agent-change-requests', [AgentChangeRequestController::class, 'store']);
        Route::get('agent-change-requests', [AgentChangeRequestController::class, 'index']);
        Route::post('agent-change-requests/{agentChangeRequest}/review', [AgentChangeRequestController::class, 'review']);

        Route::get('notifications', [NotificationController::class, 'index']);
        Route::get('notifications/unread-count', [NotificationController::class, 'unreadCount']);
        Route::post('notifications/{id}/read', [NotificationController::class, 'markAsRead']);
        Route::post('notifications/read-all', [NotificationController::class, 'markAllAsRead']);

        // SSE Stream
        Route::get('stream', StreamController::class);
    });
});
