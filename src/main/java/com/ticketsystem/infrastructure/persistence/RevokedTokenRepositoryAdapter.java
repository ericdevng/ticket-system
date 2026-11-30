package com.ticketsystem.infrastructure.persistence;

import com.ticketsystem.domain.port.out.RevokedTokenRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RevokedTokenRepositoryAdapter implements RevokedTokenRepository {

    private final RevokedTokenJpaRepository jpaRepository;

    public RevokedTokenRepositoryAdapter(RevokedTokenJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void revoke(String jti, Instant expiresAt) {
        if (jpaRepository.existsById(jti)) {
            return;
        }
        RevokedTokenEntity entity = new RevokedTokenEntity();
        entity.setJti(jti);
        entity.setExpiresAt(PersistenceTimestamps.toDatabase(expiresAt));
        entity.setCreatedAt(PersistenceTimestamps.toDatabase(Instant.now()));
        jpaRepository.save(entity);
    }

    @Override
    public boolean isRevoked(String jti) {
        return jpaRepository.existsById(jti);
    }
}
