package com.example.food_ordering_payment_service.services;

import com.example.food_ordering_payment_service.dtos.internal.WebhookPayload;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.models.WebhookEvent;
import com.example.food_ordering_payment_service.repositories.WebhookEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final WebhookEventRepository webhookEventRepository;
    private final PaymentOrchestrationService orchestrationService;
    private final ObjectMapper objectMapper;

    /**
     * Procesa un webhook de Mercado Pago
     */
    @Transactional
    public void processMercadoPagoWebhook(Map<String, Object> payload) {

        log.info("[WebhookService] Processing Mercado Pago webhook: {}", payload);

        try {
            // 1. Parsear payload
            WebhookPayload webhookPayload = parseWebhookPayload(payload);

            // 2. Verificar si ya fue procesado (idempotencia)
            String externalEventId = generateEventId(webhookPayload);
            if (webhookEventRepository.findByExternalEventIdAndDeletedFalse(externalEventId).isPresent()) {
                log.warn("[WebhookService] Webhook already processed: {}", externalEventId);
                return;
            }

            // 3. Guardar evento
            WebhookEvent event = WebhookEvent.builder()
                    .provider(PaymentProvider.MERCADO_PAGO)
                    .externalEventId(externalEventId)
                    .eventType(webhookPayload.getAction())
                    .payload(objectMapper.writeValueAsString(payload))
                    .processed(false)
                    .build();
            webhookEventRepository.save(event);

            // 4. Procesar solo si es tipo "payment"
            if (!"payment".equals(webhookPayload.getType())) {
                log.debug("[WebhookService] Ignoring non-payment webhook: {}", webhookPayload.getType());
                event.setProcessed(true);
                webhookEventRepository.save(event);
                return;
            }

            // 5. Obtener detalles del pago de MP
            String status = getPaymentStatusFromMercadoPago(webhookPayload.getDataId());

            // 6. Actualizar PaymentIntent
            UUID paymentIntentId = UUID.fromString(webhookPayload.getExternalReference());
            orchestrationService.completePaymentFromWebhook(
                    paymentIntentId,
                    webhookPayload.getDataId().toString(),
                    status
            );

            // 7. Marcar como procesado
            event.setProcessed(true);
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);

            log.info("[WebhookService] Webhook processed successfully");

        } catch (Exception e) {
            log.error("[WebhookService] Error processing webhook: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process webhook", e);
        }
    }

    private WebhookPayload parseWebhookPayload(Map<String, Object> payload) {
        String type = (String) payload.get("type");
        String action = (String) payload.get("action");

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload.get("data");
        Long dataId = data != null ? Long.parseLong(data.get("id").toString()) : null;

        // External reference vendría en la respuesta completa del payment
        String externalRef = null;
        if (payload.containsKey("external_reference")) {
            externalRef = (String) payload.get("external_reference");
        }

        return WebhookPayload.builder()
                .type(type)
                .action(action)
                .dataId(dataId)
                .externalReference(externalRef)
                .build();
    }

    private String generateEventId(WebhookPayload payload) {
        return String.format("%s-%d", payload.getType(), payload.getDataId());
    }


    //AQUI SEGUIR INTERIORIZANDOME API MP
    private String getPaymentStatusFromMercadoPago(Long paymentId) {
        // Aquí deberías consultar el API de MP para obtener el status actual
        // Por simplicidad, asumimos que viene en el webhook
        return "approved"; // TODO: Implementar consulta real
    }
}
