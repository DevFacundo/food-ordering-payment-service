package com.example.food_ordering_payment_service.services;

import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.MercadoPagoQrResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.enums.TransactionType;
import com.example.food_ordering_payment_service.exceptions.PaymentNotFoundException;
import com.example.food_ordering_payment_service.mappers.PaymentMapper;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.utils.IdempotencyHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentOrchestrationService {

    private final PaymentIntentRepository paymentIntentRepository;
    private final MercadoPagoQrService mercadoPagoQrService;
    private final FoodOrderingApiClient foodOrderingApiClient;
    private final PaymentMapper paymentMapper;

    /**
     * Inicia un pago con Mercado Pago (QR/Deep Link)
     */
    @Transactional
    public PaymentInitiationResponse initiateMercadoPagoPayment(PaymentInitiationRequest request) {

        log.info("[PaymentOrchestration] Initiating MP payment: mainPaymentId={}, amount={}",
                request.getMainPaymentId(), request.getAmount());

        // 1. Validar idempotencia
        String idempotencyKey = IdempotencyHelper.generateKey(
                request.getFoodVenueId(),
                request.getMainPaymentId(),
                request.getOrderIds()
        );

        PaymentIntent existingIntent = paymentIntentRepository
                .findByIdempotencyKeyAndDeletedFalse(idempotencyKey)
                .orElse(null);

        if (existingIntent != null) {
            log.warn("[PaymentOrchestration] Duplicate payment detected, returning existing: {}",
                    existingIntent.getPublicId());
            return paymentMapper.toInitiationResponse(existingIntent);
        }

        // 2. Crear PaymentIntent
        PaymentIntent paymentIntent = paymentMapper.toEntity(request);
        paymentIntent.setIdempotencyKey(idempotencyKey);
        paymentIntent.setProvider(PaymentProvider.MERCADO_PAGO);
        paymentIntent = paymentIntentRepository.save(paymentIntent);

        log.debug("[PaymentOrchestration] PaymentIntent created: {}", paymentIntent.getPublicId());

        try {
            // 3. Crear QR en Mercado Pago
            MercadoPagoQrResponse mpResponse = mercadoPagoQrService.createQrPayment(paymentIntent);

            // 4. Crear transacción
            PaymentTransaction transaction = PaymentTransaction.builder()
                    .paymentIntent(paymentIntent)
                    .provider(PaymentProvider.MERCADO_PAGO)
                    .type(TransactionType.CHARGE)
                    .status(TransactionStatus.PENDING)
                    .amount(paymentIntent.getAmount())
                    .currency(paymentIntent.getCurrency())
                    .externalReference(mpResponse.getPaymentId())
                    .qrData(mpResponse.getQrData())
                    .deepLink(mpResponse.getDeepLink())
                    .providerResponse(mpResponse.toString())
                    .build();

            paymentIntent.addTransaction(transaction);
            paymentIntentRepository.save(paymentIntent);

            log.info("[PaymentOrchestration] MP payment initiated successfully: intent={}, qr={}",
                    paymentIntent.getPublicId(), mpResponse.getQrData() != null);

            return paymentMapper.toInitiationResponse(paymentIntent);

        } catch (Exception e) {
            log.error("[PaymentOrchestration] Failed to create MP payment: {}", e.getMessage(), e);

            // Marcar como fallido
            paymentIntent.setStatus(PaymentIntentStatus.FAILED);
            paymentIntentRepository.save(paymentIntent);

            throw new RuntimeException("Error al iniciar pago con Mercado Pago", e);
        }
    }

    /**
     * Confirma un pago en efectivo
     */
    @Transactional
    public CashPaymentResponse confirmCashPayment(CashPaymentRequest request,
                                                  UUID confirmedByUserId,
                                                  String confirmedByEmail) {

        log.info("[PaymentOrchestration] Confirming cash payment: mainPaymentId={}",
                request.getMainPaymentId());

        // 1. Crear PaymentIntent
        String idempotencyKey = IdempotencyHelper.generateCashKey(
                request.getFoodVenueId(),
                request.getMainPaymentId()
        );

        PaymentIntent paymentIntent = paymentMapper.toEntity(request);
        paymentIntent.setIdempotencyKey(idempotencyKey);
        paymentIntent.setProvider(PaymentProvider.CASH);
        paymentIntent.setStatus(PaymentIntentStatus.COMPLETED);
        paymentIntent = paymentIntentRepository.save(paymentIntent);

        // 2. Crear transacción completada
        PaymentTransaction transaction = PaymentTransaction.builder()
                .paymentIntent(paymentIntent)
                .provider(PaymentProvider.CASH)
                .type(TransactionType.CHARGE)
                .status(TransactionStatus.COMPLETED)
                .amount(paymentIntent.getAmount())
                .currency(paymentIntent.getCurrency())
                .confirmedByUserId(confirmedByUserId)
                .confirmedByEmail(confirmedByEmail)
                .completedAt(Instant.now())
                .build();

        paymentIntent.addTransaction(transaction);
        paymentIntentRepository.save(paymentIntent);

        log.info("[PaymentOrchestration] Cash payment confirmed: intent={}",
                paymentIntent.getPublicId());

        // 3. Notificar a Food Ordering API
        try {
            foodOrderingApiClient.notifyPaymentCompleted(
                    request.getMainPaymentId(),
                    paymentIntent.getPublicId()
            );
        } catch (Exception e) {
            log.error("[PaymentOrchestration] Failed to notify Food Ordering API: {}",
                    e.getMessage(), e);
            // No fallar la transacción, se puede reintentar
        }

        return paymentMapper.toCashResponse(paymentIntent);
    }

    /**
     * Consulta el estado de un pago
     */
    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(UUID paymentIntentId) {

        log.debug("[PaymentOrchestration] Getting payment status: {}", paymentIntentId);

        PaymentIntent intent = paymentIntentRepository
                .findByPublicIdAndDeletedFalse(paymentIntentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentIntentId));

        return paymentMapper.toStatusResponse(intent);
    }

    /**
     * Completa un pago desde webhook de Mercado Pago
     */
    @Transactional
    public void completePaymentFromWebhook(UUID paymentIntentId, String mpPaymentId, String status) {

        log.info("[PaymentOrchestration] Completing payment from webhook: intent={}, mpId={}, status={}",
                paymentIntentId, mpPaymentId, status);

        PaymentIntent intent = paymentIntentRepository
                .findByPublicIdAndDeletedFalse(paymentIntentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentIntentId));

        // Idempotencia: si ya está completado, no hacer nada
        if (intent.getStatus() == PaymentIntentStatus.COMPLETED) {
            log.warn("[PaymentOrchestration] Payment already completed: {}", paymentIntentId);
            return;
        }

        // Actualizar transacción
        PaymentTransaction transaction = intent.getTransactions().stream()
                .filter(t -> t.getExternalReference().equals(mpPaymentId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        if ("approved".equals(status)) {
            intent.setStatus(PaymentIntentStatus.COMPLETED);
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction.setCompletedAt(Instant.now());
        } else if ("rejected".equals(status) || "cancelled".equals(status)) {
            intent.setStatus(PaymentIntentStatus.FAILED);
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(status);
        }

        paymentIntentRepository.save(intent);

        // Notificar a Food Ordering API si fue exitoso
        if ("approved".equals(status)) {
            try {
                foodOrderingApiClient.notifyPaymentCompleted(
                        intent.getMainPaymentId(),
                        intent.getPublicId()
                );
            } catch (Exception e) {
                log.error("[PaymentOrchestration] Failed to notify Food Ordering API: {}",
                        e.getMessage(), e);
            }
        }
    }
}
