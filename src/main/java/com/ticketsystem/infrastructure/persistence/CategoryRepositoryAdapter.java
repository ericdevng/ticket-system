package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.port.out.CategoryRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CategoryRepositoryAdapter implements CategoryRepository {

    private final CategoryJpaRepository jpaRepository;

    public CategoryRepositoryAdapter(CategoryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Category> findAllOrderedByName() {
        return jpaRepository.findAllByOrderByNameAsc().stream()
                .map(CategoryPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Category> findById(Long id) {
        return jpaRepository.findById(id).map(CategoryPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsById(Long id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public boolean existsByName(String name) {
        return jpaRepository.existsByName(name);
    }

    @Override
    public boolean existsByNameAndIdNot(String name, Long id) {
        return jpaRepository.existsByNameAndIdNot(name, id);
    }

    @Override
    public boolean hasTickets(Long categoryId) {
        return jpaRepository.hasTickets(categoryId);
    }

    @Override
    public Category save(Category category) {
        return CategoryPersistenceMapper.toDomain(jpaRepository.save(CategoryPersistenceMapper.toEntity(category)));
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }
}
