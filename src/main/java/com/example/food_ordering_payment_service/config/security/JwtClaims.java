package com.example.food_ordering_payment_service.config.security;

import io.jsonwebtoken.Claims;
import lombok.Getter;

import java.util.UUID;

/**
 * Wrapper para los claims del JWT de food-ordering API
 */
@Getter
public class JwtClaims {

    private static final String USER_ID_CLAIM = "userId";
    private static final String FOOD_VENUE_ID_CLAIM = "foodVenueId";
    private static final String TABLE_SESSION_ID_CLAIM = "tableSessionId";
    private static final String PARTICIPANT_ID_CLAIM = "participantId";
    private static final String ROLE_CLAIM = "role";

    private final String userId;
    private final UUID foodVenueId;
    private final UUID tableSessionId;
    private final UUID participantId;
    private final String role;

    public JwtClaims(Claims claims) {
        this.userId = claims.get(USER_ID_CLAIM, String.class);

        String foodVenueIdStr = claims.get(FOOD_VENUE_ID_CLAIM, String.class);
        this.foodVenueId = foodVenueIdStr != null ? UUID.fromString(foodVenueIdStr) : null;

        String tableSessionIdStr = claims.get(TABLE_SESSION_ID_CLAIM, String.class);
        this.tableSessionId = tableSessionIdStr != null ? UUID.fromString(tableSessionIdStr) : null;

        String participantIdStr = claims.get(PARTICIPANT_ID_CLAIM, String.class);
        this.participantId = participantIdStr != null ? UUID.fromString(participantIdStr) : null;

        this.role = claims.get(ROLE_CLAIM, String.class);
    }

    public boolean hasRole(String role) {
        return this.role != null && this.role.equals(role);
    }

    public boolean hasAnyRole(String... roles) {
        if (this.role == null) return false;
        for (String r : roles) {
            if (this.role.equals(r)) return true;
        }
        return false;
    }
}