package com.example.food_ordering_payment_service.controllers;

import com.example.food_ordering_payment_service.config.security.JwtClaims;
import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;
import com.example.food_ordering_payment_service.services.PaymentOrchestrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {


    private final PaymentOrchestrationService orchestrationService;

    /**
     * Inicia un pago con Mercado Pago (QR/Deep Link)
     * Roles: CLIENT, GUEST, STAFF, ADMIN
     */
    @PostMapping("/mercadopago/initiate")
    @PreAuthorize("hasAnyRole('ROLE_CLIENT', 'ROLE_GUEST', 'ROLE_STAFF', 'ROLE_ADMIN')")
    public ResponseEntity<PaymentInitiationResponse> initiateMercadoPago(
            @Valid @RequestBody PaymentInitiationRequest request,
            @AuthenticationPrincipal JwtClaims claims) {

        log.info("[PaymentController] POST /mercadopago/initiate: mainPaymentId={}, user={}",
                request.getMainPaymentId(), claims.getSubject());

        // Validar que el foodVenueId del request coincida con el del token
        if (!request.getFoodVenueId().equals(claims.getFoodVenueId())) {
            log.warn("[PaymentController] FoodVenueId mismatch: request={}, token={}",
                    request.getFoodVenueId(), claims.getFoodVenueId());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        PaymentInitiationResponse response = orchestrationService.initiateMercadoPagoPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Confirma un pago en efectivo
     * Roles: STAFF, ADMIN, MANAGER, ROOT
     */
    @PostMapping("/cash/confirm")
    @PreAuthorize("hasAnyRole('ROLE_STAFF', 'ROLE_ADMIN', 'ROLE_MANAGER', 'ROLE_ROOT')")
    public ResponseEntity<CashPaymentResponse> confirmCashPayment(
            @Valid @RequestBody CashPaymentRequest request,
            @AuthenticationPrincipal JwtClaims claims) {

        log.info("[PaymentController] POST /cash/confirm: mainPaymentId={}, confirmedBy={}",
                request.getMainPaymentId(), claims.getSubject());

        // Validar foodVenueId
        if (!request.getFoodVenueId().equals(claims.getFoodVenueId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        CashPaymentResponse response = orchestrationService.confirmCashPayment(
                request,
                claims.getUserId(),
                claims.getSubject()
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Consulta el estado de un pago
     * Roles: Authenticated users
     */
    @GetMapping("/{paymentIntentId}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(
            @PathVariable UUID paymentIntentId,
            @AuthenticationPrincipal JwtClaims claims) {

        log.info("[PaymentController] GET /{}/status: user={}",
                paymentIntentId, claims.getSubject());

        PaymentStatusResponse response = orchestrationService.getPaymentStatus(paymentIntentId);

        // Validar que el pago pertenezca al foodVenue del usuario
        // TODO: Agregar validación de ownership si es necesario

        return ResponseEntity.ok(response);
    }
}
