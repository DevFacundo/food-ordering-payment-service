package com.example.food_ordering_payment_service.services.implementations;

import com.example.food_ordering_payment_service.adapters.PaymentAdapterFactory;
import com.example.food_ordering_payment_service.adapters.PaymentProviderAdapter;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.models.WebhookEvent;
import com.example.food_ordering_payment_service.repositories.WebhookEventRepository;
import com.example.food_ordering_payment_service.services.WebhookService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookServiceImpl implements WebhookService {

    private final WebhookEventRepository webhookEventRepository;
    private final PaymentAdapterFactory adapterFactory;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void processMercadoPagoWebhook(Map<String, Object> payload) {
        try {
            log.info("🔔 [Webhook] Processing Mercado Pago webhook");

            Object idObj = payload.get("id");
            String webhookId = idObj != null ? idObj.toString() : null;

            if (webhookId == null) {
                log.warn("Webhook without ID");
                return;
            }

            // Idempotencia
            if (webhookEventRepository.existsByExternalEventIdAndDeletedFalse(webhookId)) {
                log.info("⚠️ [Webhook] Duplicate detected: {}", webhookId);
                return;
            }

            String type = (String) payload.get("type");
            String action = (String) payload.get("action");

            // Guardar webhook
            WebhookEvent webhookEvent = WebhookEvent.builder()
                    .externalEventId(webhookId)
                    .eventType(type)
                    .action(action)
                    .provider(PaymentProvider.MERCADO_PAGO)
                    .payload(objectMapper.writeValueAsString(payload))
                    .processed(false)
                    .retryCount(0)
                    .build();

            webhookEventRepository.save(webhookEvent);

            // Procesar según tipo
            if ("payment".equals(type)) {
                processPaymentWebhook(payload, webhookEvent);
            } else {
                log.debug("Ignoring webhook type: {}", type);
                webhookEvent.setProcessed(true);
                webhookEvent.setProcessedAt(Instant.now());
                webhookEventRepository.save(webhookEvent);
            }

        } catch (Exception e) {
            log.error("❌ [Webhook] Error processing", e);
            throw new RuntimeException("Error processing webhook", e);
        }
    }

    private void processPaymentWebhook(Map<String, Object> payload, WebhookEvent webhookEvent) {
        try {
            log.info("💰 [Webhook] Processing payment webhook");

            Map<String, Object> data = (Map<String, Object>) payload.get("data");
            if (data == null) {
                log.warn("Webhook without data");
                return;
            }

            Object paymentIdObj = data.get("id");
            if (paymentIdObj == null) {
                log.warn("Webhook without payment ID");
                return;
            }

            String mpPaymentId = paymentIdObj.toString();

            // Delegar al adapter
            PaymentProviderAdapter adapter = adapterFactory.getAdapter(PaymentProvider.MERCADO_PAGO);
            adapter.updatePaymentStatus(mpPaymentId);

            // Marcar como procesado
            webhookEvent.setProcessed(true);
            webhookEvent.setProcessedAt(Instant.now());
            webhookEventRepository.save(webhookEvent);

            log.info("✅ [Webhook] Processed successfully");

        } catch (Exception e) {
            log.error("❌ [Webhook] Error processing payment", e);
            webhookEvent.setProcessingError(e.getMessage());
            webhookEvent.setRetryCount(webhookEvent.getRetryCount() + 1);
            webhookEventRepository.save(webhookEvent);
            throw e;
        }
    }

    @Override
    public boolean validateWebhookSignature(String signature, String payload) {
        // TODO: Implementar validación en producción
        log.debug("Webhook signature validation not implemented");
        return true;
    }
}






