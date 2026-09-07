<?php

namespace App\Http\Controllers;

use App\Http\Requests\Auth\LoginRequest;
use App\Http\Requests\Auth\RegisterRequest;
use App\Services\AuthService;
use App\Support\ApiResponse;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class AuthController extends Controller
{
    public function __construct(protected AuthService $service) {} // inyeccion del service de auth

    public function register(RegisterRequest $request): JsonResponse { // registro
        $data = $this->service->register($request->validated()); // llamamos al metodo register del service de auth y le pasamos los datos validados del request
        return ApiResponse::created($data, 'Usuario registrado.'); // devolvemos la respuesta con el usuario registrado, apiresponse es una clase que se encarga de devolver las respuestas en formato json
    }

    public function login(LoginRequest $request): JsonResponse { // funcion login - pasamos requisitos y devuelve json
        $data = $this->service->login($request->validated()['email'], $request->validated()['password']); //el service lo pasamos al login y validamos mail y pass

        return ApiResponse::success($data, 'Sesión iniciada.');
    }

    public function me(Request $request): JsonResponse {
        return ApiResponse::success($request->user());
    }

    public function logout(): JsonResponse {
        $this->service->logout();

        return ApiResponse::success(null, 'Sesión cerrada.');
    }

    public function refresh(): JsonResponse {
        $data = $this->service->refresh();

        return ApiResponse::success($data, 'Token renovado.');
    }
}
