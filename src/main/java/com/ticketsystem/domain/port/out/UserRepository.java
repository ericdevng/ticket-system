package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.User;

import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    User save(User user);
}
