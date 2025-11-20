package com.example.food_ordering_payment_service.adapters;

import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.models.PaymentIntent;

public interface PaymentProviderAdapter {

    PaymentInitiationResponse createPaymentIntent(PaymentIntent paymentIntent);

    void updatePaymentStatus(String providerPaymentId);

    PaymentProvider getProvider();

    boolean supportsRealTimeProcessing();
}
