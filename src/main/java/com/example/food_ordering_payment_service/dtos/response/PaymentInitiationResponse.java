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
public class PaymentInitiationResponse {

    private UUID paymentIntentId;
    private UUID mainPaymentId;
    private String status;
    private BigDecimal amount;
    private String currency;

    // Datos del QR/Deep Link
    private String qrData;        // Base64 del QR o URL
    private String deepLink;      // Para abrir app MP
    private String externalReference; // ID de MP

    private Instant expiresAt;
    private Instant createdAt;
}