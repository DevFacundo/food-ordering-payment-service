package com.example.food_ordering_payment_service.services;
import java.util.UUID;

public interface PaymentNotificationService {
    void notifyPaymentStatus(UUID mainPaymentId, String newStatus);
}