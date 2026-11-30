package com.ticketsystem.application.service;

import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.port.in.DepartmentQueryUseCase;
import com.ticketsystem.domain.port.out.DepartmentRepository;

import java.util.List;

/**
 * Consultas de solo lectura sobre departamentos. El CRUD queda para la fase
 * de catálogos.
 */
public class DepartmentService implements DepartmentQueryUseCase {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Override
    public List<Department> listAll() {
        return departmentRepository.findAllOrderedByName();
    }
}
