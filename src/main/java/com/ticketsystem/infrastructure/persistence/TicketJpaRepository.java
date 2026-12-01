package com.ticketsystem.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface TicketJpaRepository extends JpaRepository<TicketEntity, Long> {

    /**
     * Equivalente al scope {@code visibleTo} plus los filtros del TicketService
     * legado. Los filtros nulos no restringen la consulta.
     */
    @Query("""
            SELECT t FROM TicketEntity t
            WHERE (:manager = true OR t.creatorId = :viewerId OR t.assignedAgentId = :viewerId)
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:departmentId IS NULL OR t.departmentId = :departmentId)
              AND (:categoryId IS NULL OR t.categoryId = :categoryId)
              AND (:assignedAgentId IS NULL OR t.assignedAgentId = :assignedAgentId)
              AND (:search IS NULL
                   OR LOWER(t.subject) LIKE :search
                   OR LOWER(t.description) LIKE :search)
            ORDER BY t.createdAt DESC, t.id DESC
            """)
    Page<TicketEntity> findVisible(
            @Param("manager") boolean manager,
            @Param("viewerId") Long viewerId,
            @Param("status") String status,
            @Param("priority") Integer priority,
            @Param("departmentId") Long departmentId,
            @Param("categoryId") Long categoryId,
            @Param("assignedAgentId") Long assignedAgentId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query(value = "SELECT COUNT(*) FROM comments WHERE ticket_id = :ticketId", nativeQuery = true)
    long countComments(@Param("ticketId") Long ticketId);
}
