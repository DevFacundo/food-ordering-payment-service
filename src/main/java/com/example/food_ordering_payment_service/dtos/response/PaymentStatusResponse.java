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
public class PaymentStatusResponse {

    private UUID paymentIntentId;
    private UUID mainPaymentId;
    private String status;
    private BigDecimal amount;
    private String currency;
    private String provider;

    // Transaction info
    private String transactionStatus;
    private String qrData;
    private String deepLink;

    private Instant createdAt;
    private Instant completedAt;
    private String failureReason;
}