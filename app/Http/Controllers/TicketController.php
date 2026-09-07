<?php

namespace App\Http\Controllers;

use App\Http\Requests\Ticket\AssignRequest;
use App\Http\Requests\Ticket\ChangeStatusRequest;
use App\Http\Requests\Ticket\StoreTicketRequest;
use App\Http\Requests\Ticket\UpdateTicketRequest;
use App\Models\Ticket;
use App\Services\TicketHistoryService;
use App\Services\TicketService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class TicketController extends Controller
{
    public function __construct(protected TicketService $service) {} // inyeccion del service del ticket

    public function index(Request $request): JsonResponse {
        return ApiResponse::paginated($this->service->index( // paginar los tickets del usuario autenticado con filtros opcionales
            $request->user(),
            $request->only(['status', 'priority', 'department_id', 'category_id', 'assigned_agent_id', 'search', 'per_page'])
        ));
    }

    public function store(StoreTicketRequest $request): JsonResponse {
        $ticket = $this->service->create($request->user(), $request->validated());

        return ApiResponse::created($ticket, 'Ticket creado.');
    }

    public function show(Request $request, Ticket $ticket): JsonResponse {
        return ApiResponse::success($this->service->show($request->user(), $ticket));
    }

    public function update(UpdateTicketRequest $request, Ticket $ticket): JsonResponse {
        $ticket = $this->service->update($request->user(), $ticket, $request->validated());

        return ApiResponse::success($ticket, 'Ticket actualizado.');
    }

    public function assign(AssignRequest $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->assign($request->user(), $ticket, $request->validated()['assigned_agent_id'] ?? null);

        return ApiResponse::success($ticket, 'Asignación actualizada.');
    }

    public function accept(Request $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->accept($request->user(), $ticket);

        return ApiResponse::success($ticket, 'Ticket aceptado.');
    }

    public function changeStatus(ChangeStatusRequest $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->changeStatus($request->user(), $ticket, $request->validated()['status']);

        return ApiResponse::success($ticket, 'Estado actualizado.');
    }

    public function confirmResolved(Request $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->confirmResolved($request->user(), $ticket);

        return ApiResponse::success($ticket, 'Resolución confirmada.');
    }

    public function close(Request $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->close($request->user(), $ticket);

        return ApiResponse::success($ticket, 'Ticket cerrado.');
    }

    public function reopen(Request $request, Ticket $ticket): JsonResponse{
        $ticket = $this->service->reopen($request->user(), $ticket);

        return ApiResponse::success($ticket, 'Ticket reabierto.');
    }

    public function history(Request $request, Ticket $ticket): JsonResponse{
        $this->service->authorizeCanView($request->user(), $ticket);
        $history = app(TicketHistoryService::class)->forTicket($ticket);

        return ApiResponse::success($history);
    }
}
