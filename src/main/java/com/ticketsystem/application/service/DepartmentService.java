package com.ticketsystem.application.service;

import com.ticketsystem.domain.exception.BusinessException;
import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.DepartmentUseCase;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.UserRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * CRUD de departamentos. Reproduce las reglas del CatalogService legado: solo
 * el manager puede modificar y no se puede borrar un departamento con usuarios.
 */
public class DepartmentService implements DepartmentUseCase {

    static final String MANAGER_ONLY = "Solo el gerente puede gestionar departamentos.";
    static final String HAS_USERS = "El departamento tiene registros asociados y no puede eliminarse.";

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    public List<Department> listAll() {
        return departmentRepository.findAllOrderedByName();
    }

    @Override
    public Department get(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @Override
    public Department create(User actor, String name) {
        assertManager(actor);
        Instant now = clock.instant();
        return departmentRepository.save(new Department(null, name, now, now));
    }

    @Override
    public Department update(User actor, Department department, String name) {
        assertManager(actor);
        Instant now = clock.instant();
        return departmentRepository.save(new Department(
                department.id(),
                name,
                department.createdAt(),
                now
        ));
    }

    @Override
    public void delete(User actor, Department department) {
        assertManager(actor);
        if (userRepository.existsByDepartmentId(department.id())) {
            throw new BusinessException(HAS_USERS, 422);
        }
        departmentRepository.deleteById(department.id());
    }

    private void assertManager(User actor) {
        if (actor == null || !actor.isManager()) {
            throw new BusinessException(MANAGER_ONLY, 403);
        }
    }
}
