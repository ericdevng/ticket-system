package com.ticketsystem.infrastructure.security;

import com.ticketsystem.domain.model.IssuedToken;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.model.TokenClaims;
import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.out.TokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Emisión y validación de JWT HS256. Mantiene el TTL de 60 minutos del
 * proyecto Laravel.
 */
@Component
public class JwtTokenService implements TokenService {

    private final SecretKey signingKey;
    private final Duration ttl;
    private final String issuer;
    private final Clock clock;

    public JwtTokenService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.ttl-minutes:60}") long ttlMinutes,
            @Value("${app.jwt.issuer:ticket-system}") String issuer,
            Clock clock
    ) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("app.jwt.secret debe tener al menos 32 bytes para HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.issuer = issuer;
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(User user) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(ttl);
        String jti = UUID.randomUUID().toString();

        String token = Jwts.builder()
                .id(jti)
                .issuer(issuer)
                .subject(String.valueOf(user.id()))
                .claim("email", user.email())
                .claim("role", user.role().code())
                .issuedAt(Date.from(issuedAt))
                .notBefore(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        return new IssuedToken(token, jti, expiresAt);
    }

    @Override
    public Optional<TokenClaims> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Long userId = Long.valueOf(claims.getSubject());
            Role role = Role.fromCode(claims.get("role", String.class)).orElse(null);
            return Optional.of(new TokenClaims(
                    claims.getId(),
                    userId,
                    claims.get("email", String.class),
                    role,
                    claims.getExpiration().toInstant()
            ));
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
