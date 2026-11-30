package com.ticketsystem.domain.port.out;

import java.time.Instant;

public interface RevokedTokenRepository {

    void revoke(String jti, Instant expiresAt);

    boolean isRevoked(String jti);
}
