package com.example.food_ordering_payment_service.controllers;

import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.exceptions.PaymentNotFoundException;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import com.example.food_ordering_payment_service.services.PaymentOrchestrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.fasterxml.jackson.databind.type.LogicalType.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/payment-gateway")
@RequiredArgsConstructor
@Tag(name = "Payment Gateway", description = "API para gestión de pagos")
public class PaymentController {

    private final PaymentOrchestrationService orchestrationService;
    private final PaymentIntentRepository paymentIntentRepository;
    private final FoodOrderingApiClient foodOrderingApiClient;

    @PostMapping("/initiate")
    @Operation(summary = "Iniciar un pago con Mercado Pago")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentInitiationResponse> initiatePayment(
            @RequestBody @Valid PaymentInitiationRequest request,
            @RequestHeader("Authorization") String authToken) {

        log.info("📥 POST /initiate - Payment: {}", request.getMainPaymentId());

        PaymentInitiationResponse response = orchestrationService.initiatePayment(request, authToken);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/cash")
    @Operation(summary = "Registrar un pago en efectivo")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CashPaymentResponse> processCashPayment(
            @RequestBody @Valid CashPaymentRequest request,
            Authentication authentication) {

        log.info("📥 POST /cash - Payment: {}", request.getMainPaymentId());

        String confirmedBy = authentication.getName(); // Email del usuario autenticado
        CashPaymentResponse response = orchestrationService.processCashPayment(request, confirmedBy);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/status/{paymentIntentId}")
    @Operation(summary = "Consultar el estado de un pago")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(
            @PathVariable UUID paymentIntentId) {

        log.info("📥 GET /status/{}", paymentIntentId);

        PaymentStatusResponse response = orchestrationService.getPaymentStatus(paymentIntentId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/cancel/{paymentIntentId}")
    @Operation(summary = "Cancelar un pago")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN', 'MANAGER', 'ROOT')")
    public ResponseEntity<Void> cancelPayment(@PathVariable UUID paymentIntentId) {

        log.info("📥 POST /cancel/{}", paymentIntentId);

        orchestrationService.cancelPayment(paymentIntentId);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/test/approve/{mainPaymentId}")
    @Transactional
    @Operation(summary = "TEST - Aprobar pago manualmente")
    public ResponseEntity<?> testApprovePayment(@PathVariable UUID mainPaymentId) {

        log.info("🧪 [TEST] Manually approving payment: {}", mainPaymentId);

        PaymentIntent intent = paymentIntentRepository
                .findByMainPaymentIdAndDeletedFalse(mainPaymentId)
                .orElseThrow(() -> new PaymentNotFoundException(mainPaymentId));

        // Actualizar estado
        intent.setStatus(PaymentIntentStatus.APPROVED);

        PaymentTransaction transaction = intent.getLatestTransaction();
        if (transaction != null) {
            transaction.setStatus(TransactionStatus.APPROVED);
            transaction.setCompletedAt(Instant.now());
        }

        paymentIntentRepository.save(intent);

        // Notificar a food-ordering
        foodOrderingApiClient.notifyPaymentStatusChange(mainPaymentId, "COMPLETED");

        log.info("✅ [TEST] Payment approved successfully");

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Payment approved");
        response.put("paymentId", mainPaymentId);
        response.put("status", "APPROVED");

        return ResponseEntity.ok(response);

    }


}