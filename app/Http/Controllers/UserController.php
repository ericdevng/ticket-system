<?php

namespace App\Http\Controllers;

use App\Http\Requests\User\StoreUserRequest;
use App\Http\Requests\User\UpdateUserRequest;
use App\Models\User;
use App\Services\UserService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class UserController extends Controller
{
    public function __construct(protected UserService $service) {}

    public function index(Request $request): JsonResponse{
        return ApiResponse::paginated($this->service->index($request->user(), $request->only(['role', 'department_id', 'search', 'per_page'])));
    }

    public function agents(): JsonResponse{
        return ApiResponse::success($this->service->listAgents(includeManagers: false));
    }

    public function store(StoreUserRequest $request): JsonResponse{
        $user = $this->service->store($request->user(), $request->validated());

        return ApiResponse::created($user, 'Usuario creado.');
    }

    public function show(Request $request, User $user): JsonResponse{
        return ApiResponse::success($this->service->show($request->user(), $user));
    }

    public function update(UpdateUserRequest $request, User $user): JsonResponse{
        $user = $this->service->update($request->user(), $user, $request->validated());

        return ApiResponse::success($user, 'Usuario actualizado.');
    }

    public function destroy(Request $request, User $user): JsonResponse{
        $this->service->destroy($request->user(), $user);

        return ApiResponse::success(null, 'Usuario eliminado.');
    }
}
