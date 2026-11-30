package com.ticketsystem.interfaces.rest;

import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.DepartmentUseCase;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import com.ticketsystem.interfaces.rest.dto.CatalogNameRequest;
import com.ticketsystem.interfaces.rest.dto.DepartmentResponse;
import com.ticketsystem.interfaces.rest.validation.CatalogNameValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentUseCase departmentUseCase;
    private final CatalogNameValidator nameValidator;

    public DepartmentController(DepartmentUseCase departmentUseCase, CatalogNameValidator nameValidator) {
        this.departmentUseCase = departmentUseCase;
        this.nameValidator = nameValidator;
    }

    @GetMapping
    public ApiSuccessResponse<List<DepartmentResponse>> index() {
        return listAll();
    }

    /**
     * Endpoint público que consume el formulario de registro.
     */
    @GetMapping("/list")
    public ApiSuccessResponse<List<DepartmentResponse>> list() {
        return listAll();
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<DepartmentResponse> show(@PathVariable String id) {
        return ApiSuccessResponse.ok(DepartmentResponse.from(departmentUseCase.get(parseId(id))));
    }

    @PostMapping
    public ResponseEntity<ApiSuccessResponse<DepartmentResponse>> store(
            @AuthenticationPrincipal User actor,
            @RequestBody CatalogNameRequest request
    ) {
        String name = nameValidator.validateDepartmentCreate(request);
        Department department = departmentUseCase.create(actor, name);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiSuccessResponse.ok("Departamento creado.", DepartmentResponse.from(department)));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiSuccessResponse<DepartmentResponse> update(
            @AuthenticationPrincipal User actor,
            @PathVariable String id,
            @RequestBody CatalogNameRequest request
    ) {
        Department department = departmentUseCase.get(parseId(id));
        String name = nameValidator.validateDepartmentUpdate(department.id(), request);
        Department updated = departmentUseCase.update(actor, department, name);

        return ApiSuccessResponse.ok("Departamento actualizado.", DepartmentResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ApiSuccessResponse<Void> destroy(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Department department = departmentUseCase.get(parseId(id));
        departmentUseCase.delete(actor, department);

        return ApiSuccessResponse.ok("Departamento eliminado.", null);
    }

    private ApiSuccessResponse<List<DepartmentResponse>> listAll() {
        List<DepartmentResponse> departments = departmentUseCase.listAll().stream()
                .map(DepartmentResponse::from)
                .toList();
        return ApiSuccessResponse.ok(departments);
    }

    private static Long parseId(String raw) {
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException exception) {
            throw new ResourceNotFoundException();
        }
    }
}
