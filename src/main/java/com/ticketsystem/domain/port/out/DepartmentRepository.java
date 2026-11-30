package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.Department;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository {

    List<Department> findAllOrderedByName();

    Optional<Department> findById(Long id);

    boolean existsById(Long id);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    Department save(Department department);

    void deleteById(Long id);
}
