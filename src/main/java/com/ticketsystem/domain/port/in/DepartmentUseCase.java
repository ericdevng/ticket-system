package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.model.User;

import java.util.List;

public interface DepartmentUseCase {

    List<Department> listAll();

    Department get(Long id);

    Department create(User actor, String name);

    Department update(User actor, Department department, String name);

    void delete(User actor, Department department);
}
