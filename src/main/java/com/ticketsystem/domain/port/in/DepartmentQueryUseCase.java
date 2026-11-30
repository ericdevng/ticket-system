package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.Department;

import java.util.List;

public interface DepartmentQueryUseCase {

    List<Department> listAll();
}
