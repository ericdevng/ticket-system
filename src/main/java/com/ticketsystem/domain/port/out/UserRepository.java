package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(Long id);

    boolean existsById(Long id);

    List<User> findAllByRoleOrderByName(Role role);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    User save(User user);
}
