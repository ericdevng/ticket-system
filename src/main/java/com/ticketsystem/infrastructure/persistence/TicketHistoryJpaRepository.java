package com.ticketsystem.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface TicketHistoryJpaRepository extends JpaRepository<TicketHistoryEntity, Long> {

    List<TicketHistoryEntity> findByTicketIdOrderByCreatedAtDescIdDesc(Long ticketId);
}
