package com.ticketsystem.application.service;

import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.UserUseCase;
import com.ticketsystem.domain.port.out.UserRepository;

import java.util.List;

/**
 * Consultas de usuarios usadas por la SPA. De momento solo el selector de
 * agentes para asignar tickets.
 */
public class UserService implements UserUseCase {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<User> listAgents() {
        return userRepository.findAllByRoleOrderByName(Role.AGENT);
    }
}
