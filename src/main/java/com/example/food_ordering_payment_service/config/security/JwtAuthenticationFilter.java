package com.example.food_ordering_payment_service.config.security;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final String jwtSecret;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            String token = extractToken(request);

            if (token != null && validateToken(token)) {
                Claims claims = extractClaims(token);
                JwtClaims jwtClaims = new JwtClaims(claims);

                // Crear autenticación
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                jwtClaims.getUserId(),
                                null,
                                jwtClaims.getRole() != null ?
                                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + jwtClaims.getRole())) :
                                        Collections.emptyList()
                        );

                // Guardar claims en atributos de request para acceso posterior
                request.setAttribute("jwtClaims", jwtClaims);
                request.setAttribute("foodVenueId", jwtClaims.getFoodVenueId());
                request.setAttribute("userId", jwtClaims.getUserId());

                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("✅ JWT validated for user: {} (venue: {})",
                        jwtClaims.getUserId(), jwtClaims.getFoodVenueId());
            }
        } catch (Exception e) {
            log.error("❌ Cannot set user authentication: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            log.error("❌ Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private javax.crypto.SecretKey getSigningKey() {
        byte[] keyBytes;
        try {
            keyBytes = io.jsonwebtoken.io.Decoders.BASE64.decode(jwtSecret);
        } catch (IllegalArgumentException e) {
            log.debug("JWT secret not base64 encoded, using UTF-8");
            keyBytes = jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        return io.jsonwebtoken.security.Keys.hmacShaKeyFor(keyBytes);
    }
}