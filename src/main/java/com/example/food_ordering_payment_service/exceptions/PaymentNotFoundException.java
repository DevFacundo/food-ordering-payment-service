package com.example.food_ordering_payment_service.exceptions;

import java.util.UUID;

public class PaymentNotFoundException extends RuntimeException {
    public PaymentNotFoundException(UUID paymentIntentId) {
        super("Payment intent not found: " + paymentIntentId);
    }
}
