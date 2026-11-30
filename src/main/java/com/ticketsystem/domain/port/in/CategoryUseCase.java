package com.ticketsystem.domain.port.in;

import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.User;

import java.util.List;

public interface CategoryUseCase {

    List<Category> listAll();

    Category get(Long id);

    Category create(User actor, String name);

    Category update(User actor, Category category, String name);

    void delete(User actor, Category category);
}
