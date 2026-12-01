package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.model.TicketHistory;
import com.ticketsystem.domain.model.TicketHistoryEntry;
import com.ticketsystem.domain.model.TicketUserSummary;
import com.ticketsystem.domain.port.out.TicketHistoryRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TicketHistoryRepositoryAdapter implements TicketHistoryRepository {

    private final TicketHistoryJpaRepository jpaRepository;
    private final UserJpaRepository userJpaRepository;

    public TicketHistoryRepositoryAdapter(
            TicketHistoryJpaRepository jpaRepository,
            UserJpaRepository userJpaRepository
    ) {
        this.jpaRepository = jpaRepository;
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    public TicketHistory save(TicketHistory history) {
        return TicketHistoryPersistenceMapper.toDomain(
                jpaRepository.save(TicketHistoryPersistenceMapper.toEntity(history))
        );
    }

    @Override
    public List<TicketHistoryEntry> findByTicketId(Long ticketId) {
        return jpaRepository.findByTicketIdOrderByCreatedAtDescIdDesc(ticketId).stream()
                .map(entity -> new TicketHistoryEntry(
                        TicketHistoryPersistenceMapper.toDomain(entity),
                        userSummary(entity.getUserId())
                ))
                .toList();
    }

    private TicketUserSummary userSummary(Long userId) {
        return userJpaRepository.findById(userId)
                .map(UserPersistenceMapper::toSummary)
                .orElseThrow(() -> new IllegalStateException("Usuario inexistente en historial: " + userId));
    }
}
