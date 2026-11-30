package com.ticketsystem.application.service;

import com.ticketsystem.domain.exception.BusinessException;
import com.ticketsystem.domain.exception.ResourceNotFoundException;
import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.in.CategoryUseCase;
import com.ticketsystem.domain.port.out.CategoryRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * CRUD de categorías. Reproduce las reglas del CatalogService legado: solo el
 * manager puede modificar y no se puede borrar una categoría con tickets.
 */
public class CategoryService implements CategoryUseCase {

    static final String MANAGER_ONLY = "Solo el gerente puede gestionar categorías.";
    // Texto idéntico al legado, que usa el artículo "El" para todas las
    // etiquetas del catálogo ("El categoría tiene registros asociados...").
    static final String HAS_TICKETS = "El categoría tiene registros asociados y no puede eliminarse.";

    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public CategoryService(CategoryRepository categoryRepository, Clock clock) {
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Override
    public List<Category> listAll() {
        return categoryRepository.findAllOrderedByName();
    }

    @Override
    public Category get(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @Override
    public Category create(User actor, String name) {
        assertManager(actor);
        Instant now = clock.instant();
        return categoryRepository.save(new Category(null, name, now, now));
    }

    @Override
    public Category update(User actor, Category category, String name) {
        assertManager(actor);
        Instant now = clock.instant();
        return categoryRepository.save(new Category(
                category.id(),
                name,
                category.createdAt(),
                now
        ));
    }

    @Override
    public void delete(User actor, Category category) {
        assertManager(actor);
        if (categoryRepository.hasTickets(category.id())) {
            throw new BusinessException(HAS_TICKETS, 422);
        }
        categoryRepository.deleteById(category.id());
    }

    private void assertManager(User actor) {
        if (actor == null || !actor.isManager()) {
            throw new BusinessException(MANAGER_ONLY, 403);
        }
    }
}
