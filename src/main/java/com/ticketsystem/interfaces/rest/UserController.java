package com.ticketsystem.interfaces.rest;

import com.ticketsystem.domain.port.in.UserUseCase;
import com.ticketsystem.interfaces.rest.dto.AgentResponse;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private final UserUseCase userUseCase;

    public UserController(UserUseCase userUseCase) {
        this.userUseCase = userUseCase;
    }

    /**
     * Agentes disponibles para asignar tickets (selector de la SPA).
     */
    @GetMapping("/agents")
    public ApiSuccessResponse<List<AgentResponse>> agents() {
        List<AgentResponse> agents = userUseCase.listAgents().stream()
                .map(AgentResponse::from)
                .toList();
        return ApiSuccessResponse.ok(agents);
    }
}
