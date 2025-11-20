package com.example.food_ordering_payment_service.services;

import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;

import java.util.UUID;

public interface PaymentOrchestrationService {

    PaymentInitiationResponse initiatePayment(PaymentInitiationRequest request, String authToken);

    CashPaymentResponse processCashPayment(CashPaymentRequest request, String confirmedByEmail);

    PaymentStatusResponse getPaymentStatus(UUID paymentIntentId);

    void cancelPayment(UUID paymentIntentId);
}
