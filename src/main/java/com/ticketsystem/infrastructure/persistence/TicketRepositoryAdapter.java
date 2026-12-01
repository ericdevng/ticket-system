package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.Category;
import com.ticketsystem.domain.model.Department;
import com.ticketsystem.domain.model.Ticket;
import com.ticketsystem.domain.model.TicketDetails;
import com.ticketsystem.domain.model.TicketFilter;
import com.ticketsystem.domain.model.TicketPage;
import com.ticketsystem.domain.model.TicketUserSummary;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.out.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class TicketRepositoryAdapter implements TicketRepository {

    private final TicketJpaRepository jpaRepository;
    private final UserJpaRepository userJpaRepository;
    private final DepartmentJpaRepository departmentJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;

    public TicketRepositoryAdapter(
            TicketJpaRepository jpaRepository,
            UserJpaRepository userJpaRepository,
            DepartmentJpaRepository departmentJpaRepository,
            CategoryJpaRepository categoryJpaRepository
    ) {
        this.jpaRepository = jpaRepository;
        this.userJpaRepository = userJpaRepository;
        this.departmentJpaRepository = departmentJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
    }

    @Override
    public TicketPage findVisible(TicketFilter filter, User viewer, int page, int perPage) {
        Page<TicketEntity> result = jpaRepository.findVisible(
                viewer.isManager(),
                viewer.id(),
                filter.status(),
                filter.priority(),
                filter.departmentId(),
                filter.categoryId(),
                filter.assignedAgentId(),
                likePattern(filter.search()),
                PageRequest.of(page - 1, perPage)
        );

        List<TicketDetails> items = result.getContent().stream()
                .map(TicketPersistenceMapper::toDomain)
                .map(this::details)
                .toList();

        return new TicketPage(items, result.getTotalElements(), page, perPage);
    }

    @Override
    public Optional<Ticket> findById(Long id) {
        return jpaRepository.findById(id).map(TicketPersistenceMapper::toDomain);
    }

    @Override
    public Ticket save(Ticket ticket) {
        return TicketPersistenceMapper.toDomain(jpaRepository.save(TicketPersistenceMapper.toEntity(ticket)));
    }

    @Override
    public TicketDetails details(Ticket ticket) {
        TicketUserSummary creator = userJpaRepository.findById(ticket.creatorId())
                .map(UserPersistenceMapper::toSummary)
                .orElseThrow(() -> new IllegalStateException("Creador inexistente: " + ticket.creatorId()));

        Department department = departmentJpaRepository.findById(ticket.departmentId())
                .map(DepartmentPersistenceMapper::toDomain)
                .orElseThrow(() -> new IllegalStateException("Departamento inexistente: " + ticket.departmentId()));

        Category category = categoryJpaRepository.findById(ticket.categoryId())
                .map(CategoryPersistenceMapper::toDomain)
                .orElseThrow(() -> new IllegalStateException("Categoría inexistente: " + ticket.categoryId()));

        TicketUserSummary assignedAgent = ticket.assignedAgentId() == null
                ? null
                : userJpaRepository.findById(ticket.assignedAgentId())
                        .map(UserPersistenceMapper::toSummary)
                        .orElse(null);

        return new TicketDetails(
                ticket,
                creator,
                department,
                category,
                assignedAgent,
                jpaRepository.countComments(ticket.id())
        );
    }

    private static String likePattern(String search) {
        return search == null ? null : "%" + search.toLowerCase(Locale.ROOT) + "%";
    }
}
