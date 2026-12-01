package com.ticketsystem.domain.port.out;

import com.ticketsystem.domain.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    List<Category> findAllOrderedByName();

    Optional<Category> findById(Long id);

    boolean existsById(Long id);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /**
     * Indica si la categoría está referenciada por algún ticket, para impedir
     * su borrado (misma regla que el CatalogService legado).
     */
    boolean hasTickets(Long categoryId);

    Category save(Category category);

    void deleteById(Long id);
}
