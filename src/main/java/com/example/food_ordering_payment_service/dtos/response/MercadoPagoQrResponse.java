package com.example.food_ordering_payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MercadoPagoQrResponse {
    private String paymentId;
    private String status;
    private String qrData;
    private String deepLink;
    private String externalReference;
    private Instant expiresAt;
}
