package com.example.food_ordering_payment_service.dtos.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentInitiationRequest {

    @NotNull(message = "foodVenueId es obligatorio")
    private UUID foodVenueId;

    @NotNull(message = "mainPaymentId es obligatorio")
    private UUID mainPaymentId;

    @NotEmpty(message = "Debe incluir al menos una orden")
    private List<UUID> orderIds;

    @NotNull(message = "amount es obligatorio")
    @Positive(message = "amount debe ser positivo")
    private BigDecimal amount;

    private String currency; // Opcional, default ARS

    // Info del usuario (desde JWT)
    private UUID userId;
    private String userEmail;
    private UUID tableSessionId;
    private UUID participantId;
}