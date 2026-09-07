<?php

namespace App\Http\Controllers;

use App\Http\Requests\Comment\StoreCommentRequest;
use App\Models\Ticket;
use App\Services\CommentService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class CommentController extends Controller
{
    public function __construct(protected CommentService $service) {}

    public function index(Request $request, Ticket $ticket): JsonResponse {
        return ApiResponse::success($this->service->index($request->user(), $ticket));
    }

    public function store(StoreCommentRequest $request, Ticket $ticket): JsonResponse {
        $comment = $this->service->create($request->user(), $ticket, $request->validated()['content']);

        return ApiResponse::created($comment, 'Comentario agregado.');
    }
}
