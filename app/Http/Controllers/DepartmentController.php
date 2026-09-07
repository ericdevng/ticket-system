<?php

namespace App\Http\Controllers;

use App\Http\Requests\Department\StoreDepartmentRequest;
use App\Http\Requests\Department\UpdateDepartmentRequest;
use App\Models\Department;
use App\Services\DepartmentService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class DepartmentController extends Controller
{
    public function __construct(protected DepartmentService $service) {}

    public function index(): JsonResponse {
        return ApiResponse::success($this->service->index());
    }

    public function store(StoreDepartmentRequest $request): JsonResponse {
        $department = $this->service->store($request->user(), $request->validated()['name']);

        return ApiResponse::created($department, 'Departamento creado.');
    }

    public function show(Department $department): JsonResponse {
        return ApiResponse::success($this->service->show($department->id));
    }

    public function update(UpdateDepartmentRequest $request, Department $department): JsonResponse {
        $department = $this->service->update($request->user(), $department, $request->validated()['name']);

        return ApiResponse::success($department, 'Departamento actualizado.');
    }

    public function destroy(Request $request, Department $department): JsonResponse {
        $this->service->destroy($request->user(), $department);

        return ApiResponse::success(null, 'Departamento eliminado.');
    }
}
