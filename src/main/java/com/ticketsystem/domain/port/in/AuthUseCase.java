package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.User;

public interface AuthUseCase {

    AuthResult register(RegisterCommand command);

    AuthResult login(String email, String password);

    User currentUser(Long userId);

    void logout(String token);

    String refresh(String token);
}
