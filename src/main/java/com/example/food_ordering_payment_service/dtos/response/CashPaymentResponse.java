package com.example.food_ordering_payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashPaymentResponse {
    private UUID paymentIntentId;
    private UUID mainPaymentId;
    private String status;
    private BigDecimal amount;
    private String currency;
    private Instant completedAt;
    private String confirmedByEmail;
}
