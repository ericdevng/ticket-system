<?php

namespace App\Http\Controllers;

use App\Http\Requests\AgentChangeRequest\ReviewAgentChangeRequestRequest;
use App\Http\Requests\AgentChangeRequest\StoreAgentChangeRequestRequest;
use App\Models\AgentChangeRequest;
use App\Models\Ticket;
use App\Services\AgentChangeRequestService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class AgentChangeRequestController extends Controller
{
    public function __construct(protected AgentChangeRequestService $service) {} // constructor que inyecta el servicio de cambio de agente

    public function index(Request $request): JsonResponse { // metodo que devuelve una lista de solicitudes de cambio de agente
        return ApiResponse::paginated($this->service->index(
            $request->user(), // pasamos el usuario autenticado
            $request->only(['status', 'per_page']) // pasamos los parametros de filtro y paginacion
        ));
    }

    public function store(StoreAgentChangeRequestRequest $request, Ticket $ticket): JsonResponse { // metodo que crea una solicitud de cambio de agente
        $change = $this->service->create(
            $request->user(), $ticket, // pasamos el usuario autenticado y el ticket
            $request->validated()['requested_agent_id'], // pasamos el id del agente solicitado
            $request->validated()['reason'], // pasamos la razón del cambio
        );

        return ApiResponse::created($change, 'Solicitud de cambio de agente creada.'); // devolvemos la solicitud creada
    }

    public function review(ReviewAgentChangeRequestRequest $request, AgentChangeRequest $agentChangeRequest): JsonResponse { // metodo que revisa una solicitud de cambio de agente
        $change = $this->service->review(
            $request->user(), $agentChangeRequest,
            $request->validated()['action'] === 'approve',
        );

        return ApiResponse::success($change, 'Solicitud revisada.'); // devolvemos la solicitud revisada
    }
}
