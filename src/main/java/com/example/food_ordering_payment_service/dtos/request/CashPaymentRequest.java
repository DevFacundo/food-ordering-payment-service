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

    private String currency;
    @NotNull
    @Positive
    private BigDecimal amount;

    private String metadata;
}