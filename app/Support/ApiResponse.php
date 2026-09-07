<?php

declare(strict_types=1);

namespace App\Support;

use Illuminate\Http\JsonResponse;
use Illuminate\Pagination\LengthAwarePaginator;

/*Esto es un helper que sirve para estandrizar las respuestas en json, en lugar de hacer response()->json() se puede usar este formato
con return ApiResponse::success, created, error y paginated, la ventaja es que el frontend recibe la misma estructura siempre y evita errores*/

class ApiResponse
{
    public static function success(mixed $data = null, string $message = 'OK', int $status = 200): JsonResponse { // mixed es un tipo de dato que puede ser cualquier cosa, php 8
        return response()->json([
            'success' => true,
            'message' => $message,
            'data' => $data,
        ], $status); // respuesta armada
    }

    public static function created(mixed $data = null, string $message = 'Created'): JsonResponse {
        return self::success($data, $message, 201); // confirmacion de que se creo un recurso
    }

    public static function error(string $message = 'Error', int $status = 400, mixed $errors = null): JsonResponse {
        return response()->json([
            'success' => false,
            'message' => $message,
            'errors' => $errors,
        ], $status);
    }

    public static function paginated(LengthAwarePaginator $paginator, string $message = 'OK'): JsonResponse
    {
        return response()->json([
            'success' => true,
            'message' => $message,
            'data' => $paginator->items(),
            'meta' => [
                'current_page' => $paginator->currentPage(),
                'last_page' => $paginator->lastPage(),
                'per_page' => $paginator->perPage(),
                'total' => $paginator->total(),
            ],
        ]);
    }
}
