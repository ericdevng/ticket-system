<?php

namespace App\Http\Controllers;

use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class NotificationController extends Controller
{
    public function index(Request $request): JsonResponse {
        $user = $request->user();
        $notifications = $user->notifications()->orderByDesc('created_at')->paginate($request->get('per_page', 15));

        return ApiResponse::paginated($notifications);
    }

    public function unreadCount(Request $request): JsonResponse {
        $count = $request->user()->unreadNotifications()->count();

        return ApiResponse::success(['count' => $count]);
    }

    public function markAsRead(Request $request, string $id): JsonResponse {
        $notification = $request->user()->notifications()->findOrFail($id);
        $notification->markAsRead();

        return ApiResponse::success($notification, 'Notificación marcada como leída.');
    }

    public function markAllAsRead(Request $request): JsonResponse {
        $request->user()->unreadNotifications()->update(['read_at' => now()]);

        return ApiResponse::success(null, 'Todas las notificaciones marcadas como leídas.');
    }
}
