package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class DepartmentRepositoryAdapter implements DepartmentRepository {

    private final DepartmentJpaRepository jpaRepository;

    public DepartmentRepositoryAdapter(DepartmentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Department> findAllOrderedByName() {
        return jpaRepository.findAllByOrderByNameAsc().stream()
                .map(DepartmentPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Department> findById(Long id) {
        return jpaRepository.findById(id).map(DepartmentPersistenceMapper::toDomain);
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
    public Department save(Department department) {
        return DepartmentPersistenceMapper.toDomain(jpaRepository.save(DepartmentPersistenceMapper.toEntity(department)));
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }
}
