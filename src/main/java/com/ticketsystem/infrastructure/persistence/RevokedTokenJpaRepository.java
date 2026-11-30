package com.ticketsystem.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface RevokedTokenJpaRepository extends JpaRepository<RevokedTokenEntity, String> {
}
