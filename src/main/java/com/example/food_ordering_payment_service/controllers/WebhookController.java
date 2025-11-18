package com.example.food_ordering_payment_service.controllers;

import com.example.food_ordering_payment_service.services.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class WebhookController {
    private final WebhookService webhookService;

    /**
     * Recibe webhooks de Mercado Pago
     *
     * Ejemplo de payload:
     * {
     *   "id": 12345678,
     *   "action": "payment.updated",
     *   "data": {
     *     "id": "1234567890"
     *   },
     *   "type": "payment"
     * }
     */
    @PostMapping("/mercadopago")
    public ResponseEntity<Map<String, String>> handleMercadoPagoWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "x-signature", required = false) String signature,
            @RequestHeader(value = "x-request-id", required = false) String requestId) {

        log.info("[WebhookController] Received Mercado Pago webhook: type={}, requestId={}",
                payload.get("type"), requestId);

        try {
            // TODO: Validar firma del webhook (por seguridad)
            // if (signature != null) {
            //     boolean isValid = validateSignature(payload, signature);
            //     if (!isValid) {
            //         return ResponseEntity.status(401).body(Map.of("error", "Invalid signature"));
            //     }
            // }

            webhookService.processMercadoPagoWebhook(payload);

            log.info("[WebhookController] Webhook processed successfully");
            return ResponseEntity.ok(Map.of("status", "processed"));

        } catch (Exception e) {
            log.error("[WebhookController] Error processing webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}
