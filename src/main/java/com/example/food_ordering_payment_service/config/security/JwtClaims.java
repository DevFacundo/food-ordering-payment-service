package com.example.food_ordering_payment_service.config.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtClaims {
    private String subject; // email
    private UUID userId;
    private UUID foodVenueId;
    private UUID tableSessionId;
    private UUID participantId;
    private List<String> roles;
}