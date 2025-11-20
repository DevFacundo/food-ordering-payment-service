package com.example.food_ordering_payment_service.controllers;

import com.example.food_ordering_payment_service.services.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Enumeration;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Tag(name = "Webhooks", description = "Endpoints para recibir notificaciones de proveedores de pago")
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping("/mercadopago")
    @Operation(summary = "Webhook de Mercado Pago",
            description = "Recibe notificaciones de cambios de estado de pagos")
    public ResponseEntity<Void> handleMercadoPagoWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "x-signature", required = false) String signature,
            @RequestHeader(value = "x-request-id", required = false) String requestId) {

        log.info("🔔 [Webhook] Received Mercado Pago notification - Request ID: {}", requestId);

        try {
            // TODO: Validar firma en producción
            // if (!webhookService.validateWebhookSignature(signature, payload)) {
            //     log.warn("Invalid webhook signature");
            //     return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            // }

            webhookService.processMercadoPagoWebhook(payload);

            // Siempre devolver 200 para que MP no reintente
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("❌ [Webhook] Error processing webhook", e);
            // Devolver 200 de todas formas para evitar reintentos innecesarios
            // El webhook ya está guardado como FAILED para reintentos internos
            return ResponseEntity.ok().build();
        }
    }

    @GetMapping("/mercadopago")
    @Operation(summary = "Webhook de Mercado Pago - GET")
    public ResponseEntity<Void> handleMercadoPagoWebhookGet(
            @RequestParam(required = false) Map<String, String> allParams,
            HttpServletRequest request) {

        log.info("🔔 [Webhook GET] Received");
        log.info("📋 [Webhook GET] Query String: {}", request.getQueryString());
        log.info("📋 [Webhook GET] All Params: {}", allParams);
        log.info("📋 [Webhook GET] Request URI: {}", request.getRequestURI());

        // Loguear todos los headers
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            log.info("📋 [Webhook GET] Header {}: {}", headerName, request.getHeader(headerName));
        }

        return ResponseEntity.ok().build();
    }
}