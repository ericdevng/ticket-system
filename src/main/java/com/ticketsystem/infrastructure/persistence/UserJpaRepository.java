package com.ticketsystem.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmail(String email);

    List<UserEntity> findAllByRoleOrderByNameAsc(String role);

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);
}
