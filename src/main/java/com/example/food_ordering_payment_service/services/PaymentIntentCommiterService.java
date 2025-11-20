package com.example.food_ordering_payment_service.services;

import com.example.food_ordering_payment_service.models.PaymentIntent;

import java.util.UUID;

public interface PaymentIntentCommiterService {
    PaymentIntent commitPaymentStatus(UUID paymentId, String status);
}