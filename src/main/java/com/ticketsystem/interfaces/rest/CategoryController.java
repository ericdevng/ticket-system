package com.ticketsystem.interfaces.rest;

import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.CategoryUseCase;
import com.ticketsystem.interfaces.rest.dto.ApiSuccessResponse;
import com.ticketsystem.interfaces.rest.dto.CatalogNameRequest;
import com.ticketsystem.interfaces.rest.dto.CategoryResponse;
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
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryUseCase categoryUseCase;
    private final CatalogNameValidator nameValidator;

    public CategoryController(CategoryUseCase categoryUseCase, CatalogNameValidator nameValidator) {
        this.categoryUseCase = categoryUseCase;
        this.nameValidator = nameValidator;
    }

    @GetMapping
    public ApiSuccessResponse<List<CategoryResponse>> index() {
        List<CategoryResponse> categories = categoryUseCase.listAll().stream()
                .map(CategoryResponse::from)
                .toList();
        return ApiSuccessResponse.ok(categories);
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<CategoryResponse> show(@PathVariable String id) {
        return ApiSuccessResponse.ok(CategoryResponse.from(categoryUseCase.get(parseId(id))));
    }

    @PostMapping
    public ResponseEntity<ApiSuccessResponse<CategoryResponse>> store(
            @AuthenticationPrincipal User actor,
            @RequestBody CatalogNameRequest request
    ) {
        String name = nameValidator.validateCategoryCreate(request);
        Category category = categoryUseCase.create(actor, name);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiSuccessResponse.ok("Categoría creada.", CategoryResponse.from(category)));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiSuccessResponse<CategoryResponse> update(
            @AuthenticationPrincipal User actor,
            @PathVariable String id,
            @RequestBody CatalogNameRequest request
    ) {
        Category category = categoryUseCase.get(parseId(id));
        String name = nameValidator.validateCategoryUpdate(category.id(), request);
        Category updated = categoryUseCase.update(actor, category, name);

        return ApiSuccessResponse.ok("Categoría actualizada.", CategoryResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ApiSuccessResponse<Void> destroy(
            @AuthenticationPrincipal User actor,
            @PathVariable String id
    ) {
        Category category = categoryUseCase.get(parseId(id));
        categoryUseCase.delete(actor, category);

        return ApiSuccessResponse.ok("Categoría eliminada.", null);
    }

    private static Long parseId(String raw) {
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException exception) {
            throw new ResourceNotFoundException();
        }
    }
}
