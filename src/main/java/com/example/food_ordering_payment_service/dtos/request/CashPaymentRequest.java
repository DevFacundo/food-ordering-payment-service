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
public class CashPaymentRequest {

    @NotNull
    private UUID foodVenueId;

    @NotNull
    private UUID mainPaymentId;

    @NotEmpty
    private List<UUID> orderIds;

    @NotNull
    @Positive
    private BigDecimal amount;

    // Info del cliente que pagó
    private UUID userId;
    private String userEmail;
}