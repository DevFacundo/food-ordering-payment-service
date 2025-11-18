package com.example.food_ordering_payment_service.config.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class JwtExtractor {

    @Value("${jwt.secret}")
    private String jwtSecret;

    public JwtClaims extractClaims(String token) {
        SecretKey key = getSignatureKey();

        Claims claims = Jwts.parser()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();

        return JwtClaims.builder()
                .subject(claims.getSubject())
                .userId(UUID.fromString(claims.get("userId", String.class)))
                .foodVenueId(extractUUID(claims, "foodVenueId"))
                .tableSessionId(extractUUID(claims, "tableSessionId"))
                .participantId(extractUUID(claims, "participantId"))
                .roles(claims.get("roles", List.class))
                .build();
    }
    private SecretKey getSignatureKey() {
        byte[] keyBytes;
        try {
            keyBytes = io.jsonwebtoken.io.Decoders.BASE64.decode(jwtSecret);
        } catch (IllegalArgumentException e) {
            log.warn("JWT secret not base64, using UTF-8");
            keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private UUID extractUUID(Claims claims, String key) {
        String value = claims.get(key, String.class);
        return value != null ? UUID.fromString(value) : null;
    }
}