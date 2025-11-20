package com.example.food_ordering_payment_service.services;

import java.util.UUID;

public interface FoodOrderingApiClient {

    void validatePaymentExists(UUID paymentId, String authToken);

    void notifyPaymentStatusChange(UUID paymentId, String newStatus);
}
