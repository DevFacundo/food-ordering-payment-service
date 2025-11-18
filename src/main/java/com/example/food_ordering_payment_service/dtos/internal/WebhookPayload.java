package com.example.food_ordering_payment_service.dtos.internal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookPayload {

    private String type;           // "payment"
    private String action;         // "payment.updated"
    private Long dataId;           // ID del pago en MP
    private String externalReference; // UUID del PaymentIntent
}