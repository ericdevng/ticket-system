package com.ticketsystem.interfaces.rest;

import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.port.in.DepartmentQueryUseCase;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import com.ticketsystem.interfaces.rest.dto.DepartmentResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentQueryUseCase departmentQueryUseCase;

    public DepartmentController(DepartmentQueryUseCase departmentQueryUseCase) {
        this.departmentQueryUseCase = departmentQueryUseCase;
    }

    @GetMapping("/list")
    public ApiSuccessResponse<List<DepartmentResponse>> list() {
        List<DepartmentResponse> departments = departmentQueryUseCase.listAll().stream()
                .map(DepartmentResponse::from)
                .toList();
        return ApiSuccessResponse.ok(departments);
    }
}
