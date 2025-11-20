package com.example.food_ordering_payment_service.services.implementations;

import com.example.food_ordering_payment_service.adapters.PaymentAdapterFactory;
import com.example.food_ordering_payment_service.adapters.PaymentProviderAdapter;
import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.exceptions.DuplicatePaymentException;
import com.example.food_ordering_payment_service.exceptions.InvalidPaymentStatusException;
import com.example.food_ordering_payment_service.exceptions.PaymentNotFoundException;
import com.example.food_ordering_payment_service.mappers.PaymentMapper;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import com.example.food_ordering_payment_service.services.PaymentNotificationService;
import com.example.food_ordering_payment_service.services.PaymentOrchestrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentOrchestrationServiceImpl implements PaymentOrchestrationService {

    private final PaymentIntentRepository paymentIntentRepository;
    private final PaymentAdapterFactory adapterFactory;
    private final FoodOrderingApiClient foodOrderingApiClient;
    private final PaymentMapper paymentMapper;
    private final PaymentNotificationService paymentNotificationService;

    @Override
    @Transactional
    public PaymentInitiationResponse initiatePayment(PaymentInitiationRequest request, String authToken) {
        log.info("🟢 [Orchestrator] Initiating payment: {}", request.getMainPaymentId());

        // 1. Validar que existe en food-ordering
        foodOrderingApiClient.validatePaymentExists(request.getMainPaymentId(), authToken);

        // 2. Verificar idempotencia
        if (request.getIdempotencyKey() != null) {
            paymentIntentRepository.findByIdempotencyKeyAndDeletedFalse(request.getIdempotencyKey())
                    .ifPresent(existing -> {
                        throw new DuplicatePaymentException("Pago duplicado");
                    });
        }

        // 3. Verificar que no existe ya
        paymentIntentRepository.findByMainPaymentIdAndDeletedFalse(request.getMainPaymentId())
                .ifPresent(existing -> {
                    if (existing.getStatus() != PaymentIntentStatus.CANCELLED &&
                            existing.getStatus() != PaymentIntentStatus.EXPIRED) {
                        throw new DuplicatePaymentException("Ya existe un pago activo");
                    }
                });

        // 4. Crear PaymentIntent
        PaymentIntent paymentIntent = paymentMapper.toEntity(request);
        paymentIntent.setStatus(PaymentIntentStatus.PENDING);
        paymentIntent = paymentIntentRepository.save(paymentIntent);

        // 5. Delegar al adapter correspondiente
        PaymentProviderAdapter adapter = adapterFactory.getAdapter(request.getProvider());
        return adapter.createPaymentIntent(paymentIntent);
    }

    @Override
    @Transactional
    public CashPaymentResponse processCashPayment(CashPaymentRequest request, String confirmedByEmail) {
        log.info("💵 [Orchestrator] Processing cash payment: {}", request.getMainPaymentId());

        // Verificar si ya existe
        PaymentIntent paymentIntent = paymentIntentRepository
                .findByMainPaymentIdAndDeletedFalse(request.getMainPaymentId())
                .orElseGet(() -> {
                    PaymentIntent newIntent = paymentMapper.toEntity(request);
                    newIntent.setStatus(PaymentIntentStatus.PENDING);
                    return paymentIntentRepository.save(newIntent);
                });

        // Delegar al adapter de CASH
        PaymentProviderAdapter cashAdapter = adapterFactory.getAdapter(
                com.example.food_ordering_payment_service.enums.PaymentProvider.CASH);

        // El adaptador actualiza el estado del PaymentIntent a COMPLETED y lo guarda en la BD
        // (dentro de esta transacción).
        PaymentInitiationResponse response = cashAdapter.createPaymentIntent(paymentIntent);

        // IMPORTANTE: Tras el retorno, el PaymentIntent ya está guardado/actualizado.
        // La transacción principal hará COMMIT al salir de este método.

        // 1. Delegar la notificación externa al servicio dedicado (FUERA de la transacción principal).
        // Esto asegura que el COMMIT de la BD se realice antes de la llamada bloqueante a la API externa.
        log.info("✅ [Orchestrator] Cash payment processed locally. Notifying external API...");

        paymentNotificationService.notifyPaymentStatus(
                response.getMainPaymentId(), response.getStatus()); // <- CORREGIDO: Eliminado .name()

        log.info("✅ [Orchestrator] External notification delegated.");

        return CashPaymentResponse.builder()
                .paymentIntentId(response.getPaymentIntentId())
                .mainPaymentId(response.getMainPaymentId())
                .status(response.getStatus())
                .amount(response.getAmount())
                .currency(response.getCurrency())
                .completedAt(response.getExpiresAt())
                .confirmedByEmail(confirmedByEmail)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(UUID paymentIntentId) {
        log.info("🔍 [Orchestrator] Getting status: {}", paymentIntentId);

        PaymentIntent paymentIntent = paymentIntentRepository
                .findByPublicIdAndDeletedFalse(paymentIntentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentIntentId));

        return paymentMapper.toStatusResponse(paymentIntent);
    }

    @Override
    @Transactional
    public void cancelPayment(UUID paymentIntentId) {
        log.info("❌ [Orchestrator] Cancelling payment: {}", paymentIntentId);

        PaymentIntent paymentIntent = paymentIntentRepository
                .findByPublicIdAndDeletedFalse(paymentIntentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentIntentId));

        if (paymentIntent.getStatus() == PaymentIntentStatus.APPROVED ||
                paymentIntent.getStatus() == PaymentIntentStatus.COMPLETED) {
            throw new InvalidPaymentStatusException("No se puede cancelar un pago completado");
        }

        // 1. Actualizar el estado y hacer el commit de BD (la transacción finaliza al retornar)
        paymentIntent.setStatus(PaymentIntentStatus.CANCELLED);
        paymentIntentRepository.save(paymentIntent);

        log.info("✅ [Orchestrator] Payment cancelled locally. Notifying external API...");

        // 2. Delegar la notificación al servicio dedicado (FUERA de la transacción principal)
        // Esto permite que el commit de arriba ocurra antes de que el hilo se bloquee.
        paymentNotificationService.notifyPaymentStatus(
                paymentIntent.getMainPaymentId(), "CANCELLED");

        log.info("✅ [Orchestrator] External notification attempted.");
    }
}