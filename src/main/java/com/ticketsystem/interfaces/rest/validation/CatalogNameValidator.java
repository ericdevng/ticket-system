package com.ticketsystem.interfaces.rest.validation;

import com.ticketsystem.domain.exception.ValidationFailureException;
import com.ticketsystem.domain.port.out.CategoryRepository;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.interfaces.rest.dto.CatalogNameRequest;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validación de los catálogos, equivalente a los FormRequest de Laravel
 * ({@code required|string|max:255|unique}). Se ejecuta antes del servicio, de
 * modo que un empleado que envía un nombre duplicado recibe 422 igual que en el
 * backend original.
 */
@Component
public class CatalogNameValidator {

    private static final int MAX_LENGTH = 255;

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;

    public CatalogNameValidator(
            DepartmentRepository departmentRepository,
            CategoryRepository categoryRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
    }

    public String validateDepartmentCreate(CatalogNameRequest request) {
        return validate(request, true, null);
    }

    public String validateDepartmentUpdate(Long id, CatalogNameRequest request) {
        return validate(request, true, id);
    }

    public String validateCategoryCreate(CatalogNameRequest request) {
        return validate(request, false, null);
    }

    public String validateCategoryUpdate(Long id, CatalogNameRequest request) {
        return validate(request, false, id);
    }

    private String validate(CatalogNameRequest request, boolean department, Long ignoredId) {
        Map<String, List<String>> errors = new LinkedHashMap<>();
        String name = request == null ? null : trim(request.name());

        if (isBlank(name)) {
            add(errors, required());
        } else if (length(name) > MAX_LENGTH) {
            add(errors, max());
        } else if (exists(name, department, ignoredId)) {
            add(errors, unique());
        }

        if (!errors.isEmpty()) {
            throw new ValidationFailureException(errors);
        }

        return name;
    }

    private boolean exists(String name, boolean department, Long ignoredId) {
        if (department) {
            return ignoredId == null
                    ? departmentRepository.existsByName(name)
                    : departmentRepository.existsByNameAndIdNot(name, ignoredId);
        }
        return ignoredId == null
                ? categoryRepository.existsByName(name)
                : categoryRepository.existsByNameAndIdNot(name, ignoredId);
    }

    private void add(Map<String, List<String>> errors, String message) {
        errors.computeIfAbsent("name", key -> new java.util.ArrayList<>()).add(message);
    }

    private String required() {
        return "El campo nombre es obligatorio.";
    }

    private String max() {
        return "El campo nombre no debe exceder los " + MAX_LENGTH + " caracteres.";
    }

    private String unique() {
        return "El valor de nombre ya está en uso.";
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    private static int length(String value) {
        return value.codePointCount(0, value.length());
    }
}
