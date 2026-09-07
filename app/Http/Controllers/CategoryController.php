<?php

namespace App\Http\Controllers;

use App\Http\Requests\Category\StoreCategoryRequest;
use App\Http\Requests\Category\UpdateCategoryRequest;
use App\Models\Category;
use App\Services\CategoryService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class CategoryController extends Controller
{
    public function __construct(protected CategoryService $service) {} // inyeccion de servicio de categoria

    public function index(): JsonResponse {
        return ApiResponse::success($this->service->index());
    }

    public function store(StoreCategoryRequest $request): JsonResponse {
        $category = $this->service->store($request->user(), $request->validated()['name']);

        return ApiResponse::created($category, 'Categoría creada.');
    }

    public function show(Category $category): JsonResponse {
        return ApiResponse::success($this->service->show($category->id));
    }

    public function update(UpdateCategoryRequest $request, Category $category): JsonResponse {
        $category = $this->service->update($request->user(), $category, $request->validated()['name']);

        return ApiResponse::success($category, 'Categoría actualizada.');
    }

    public function destroy(Request $request, Category $category): JsonResponse {
        $this->service->destroy($request->user(), $category);

        return ApiResponse::success(null, 'Categoría eliminada.');
    }
}
