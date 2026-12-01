package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.User;

import java.util.List;

public interface UserUseCase {

    /**
     * Agentes ordenados por nombre, para el selector de asignación.
     */
    List<User> listAgents();
}
