package com.example.food_ordering_payment_service.dtos.internals;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCompletionNotification {

    private UUID paymentIntentId;
    private Instant completedAt;
}










