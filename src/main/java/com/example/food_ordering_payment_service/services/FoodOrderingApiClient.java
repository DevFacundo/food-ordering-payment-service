package com.example.food_ordering_payment_service.services;


import com.example.food_ordering_payment_service.dtos.internal.PaymentCompletionNotification;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FoodOrderingApiClient {

    private final WebClient webClient;

    @Value("${food-ordering-api.base-url}")
    private String baseUrl;

    @Value("${food-ordering-api.internal-secret}")
    private String internalSecret;

    /**
     * Notifica a Food Ordering API que un pago fue completado
     */
    public void notifyPaymentCompleted(UUID mainPaymentId, UUID paymentIntentId) {

        log.info("[FoodOrderingApiClient] Notifying payment completion: mainPaymentId={}, intentId={}",
                mainPaymentId, paymentIntentId);

        String url = baseUrl + "/internal/payments/" + mainPaymentId + "/complete";

        PaymentCompletionNotification notification = PaymentCompletionNotification.builder()
                .paymentIntentId(paymentIntentId)
                .completedAt(Instant.now())
                .build();

        try {
            webClient.post()
                    .uri(url)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header("X-Internal-Secret", internalSecret)
                    .bodyValue(notification)
                    .retrieve()
                    .toBodilessEntity()
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2))
                            .maxBackoff(Duration.ofSeconds(10)))
                    .block();

            log.info("[FoodOrderingApiClient] Payment completion notified successfully");

        } catch (Exception e) {
            log.error("[FoodOrderingApiClient] Failed to notify payment completion: {}",
                    e.getMessage(), e);
            throw new RuntimeException("Failed to notify Food Ordering API", e);
        }
    }
}
