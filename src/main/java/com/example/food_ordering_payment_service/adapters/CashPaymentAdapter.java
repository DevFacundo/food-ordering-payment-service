package com.example.food_ordering_payment_service.adapters;

import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.enums.TransactionType;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class CashPaymentAdapter implements PaymentProviderAdapter {

    private final PaymentIntentRepository paymentIntentRepository;

    // Se eliminó la dependencia FoodOrderingApiClient, ya que la notificación
    // externa ahora es responsabilidad del PaymentOrchestrationService.

    @Override
    public PaymentInitiationResponse createPaymentIntent(PaymentIntent paymentIntent) {
        log.info("💵 [Cash] Processing instant cash payment: {}", paymentIntent.getMainPaymentId());

        // 1. Crear la transacción local (Aprobada inmediatamente)
        PaymentTransaction transaction = PaymentTransaction.builder()
                .paymentIntent(paymentIntent)
                .type(TransactionType.CASH)
                .status(TransactionStatus.APPROVED)
                .completedAt(Instant.now())
                .retryCount(0)
                .build();

        // 2. Actualizar el estado del PaymentIntent
     //   paymentIntent.addTransaction(transaction);
     //   paymentIntent.setStatus(PaymentIntentStatus.COMPLETED);
        // La persistencia (save) se realiza al finalizar la transacción en el servicio orquestador.

        // Se eliminó el código de notificación externa. Esta acción ahora es manejada
        // por PaymentOrchestrationServiceImpl después de la persistencia en la BD.

        return PaymentInitiationResponse.builder()
                .paymentIntentId(paymentIntent.getPublicId())
                .mainPaymentId(paymentIntent.getMainPaymentId())
                .status(PaymentIntentStatus.COMPLETED.name())
                .amount(paymentIntent.getAmount())
                .currency(paymentIntent.getCurrency())
                .expiresAt(Instant.now()) // Ya completado
                .build();
    }

    @Override
    public void updatePaymentStatus(String providerPaymentId) {
        // Cash no tiene actualizaciones asíncronas
        log.debug("[Cash] No status updates needed for cash payments");
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.CASH;
    }

    @Override
    public boolean supportsRealTimeProcessing() {
        return true; // Efectivo es instantáneo
    }
}