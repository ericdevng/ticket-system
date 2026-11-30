package com.ticketsystem.infrastructure.security;

import com.ticketsystem.domain.model.User;
import com.ticketsystem.domain.port.out.RevokedTokenRepository;
import com.ticketsystem.domain.port.out.TokenService;
import com.ticketsystem.domain.port.out.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Equivalente al guard JWT de Laravel: lee el Bearer token, valida firma y
 * expiración, comprueba la blacklist y carga el usuario autenticado.
 *
 * <p>Para SSE acepta también {@code ?token=} porque EventSource no permite
 * cabeceras personalizadas.</p>
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String STREAM_PATH = "/api/v1/stream";

    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;

    public JwtAuthenticationFilter(
            TokenService tokenService,
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository
    ) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        resolveToken(request)
                .filter(token -> SecurityContextHolder.getContext().getAuthentication() == null)
                .ifPresent(token -> authenticate(token, request));

        filterChain.doFilter(request, response);
    }

    private void authenticate(String token, HttpServletRequest request) {
        tokenService.parse(token)
                .filter(claims -> !revokedTokenRepository.isRevoked(claims.jti()))
                .flatMap(claims -> userRepository.findById(claims.userId()))
                .ifPresent(user -> {
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            user,
                            token,
                            authorities(user)
                    );
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                });
    }

    private List<SimpleGrantedAuthority> authorities(User user) {
        return List.of(new SimpleGrantedAuthority(
                "ROLE_" + user.role().code().toUpperCase(Locale.ROOT)
        ));
    }

    private java.util.Optional<String> resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                return java.util.Optional.of(token);
            }
        }

        if (STREAM_PATH.equals(request.getRequestURI())) {
            String queryToken = request.getParameter("token");
            if (queryToken != null && !queryToken.isBlank()) {
                return java.util.Optional.of(queryToken);
            }
        }

        return java.util.Optional.empty();
    }
}
