package com.example.food_ordering_payment_service.services.implementations;


import com.example.food_ordering_payment_service.dtos.internals.PaymentCompletionNotification;
import com.example.food_ordering_payment_service.exceptions.PaymentNotFoundException;
import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import reactor.core.Exceptions;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FoodOrderingApiClientImpl implements FoodOrderingApiClient {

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

    @Override
    public void validatePaymentExists(UUID paymentId, String authToken) {
        String url = baseUrl + "/payments/" + paymentId;

        try {
            webClient.get()
                    .uri(url)
                    .headers(headers -> headers.setBearerAuth(authToken.replace("Bearer ", "")))
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            response -> response.bodyToMono(String.class)
                                    .map(body -> new PaymentNotFoundException(paymentId)))
                    .toBodilessEntity()
                    .block();

            log.debug("✅ Payment validated: {}", paymentId);

        } catch (WebClientException e) {
            log.error("❌ Error validating payment: {}", paymentId, e);
            throw new PaymentNotFoundException(paymentId);
        }
    }

    @Override
    public void notifyPaymentStatusChange(UUID paymentId, String newStatus) {

        log.info("[FoodOrderingApiClient] Notifying payment status change: Payment: {}, Status: {}",
                paymentId, newStatus);

        try {
            webClient.patch()
                    .uri(baseUrl + "/payments/" + paymentId + "/status?status=" + newStatus)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header("X-Internal-Secret", internalSecret)
                    .retrieve()
                    .toBodilessEntity()
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2))
                            .maxBackoff(Duration.ofSeconds(10)))
                    .block();

            log.info("✅ Food Ordering API notified - Payment: {}, Status: {}", paymentId, newStatus);

        } catch (Exception e) {
            Throwable rootCause = Exceptions.unwrap(e);
            log.error("❌ Error notifying Food Ordering API for payment: {} - Root Cause: {}",
                    paymentId, rootCause.getMessage());

            // log.error("❌ Error notifying Food Ordering API for payment: {}", paymentId, e);
            // NO lanzamos excepción para no fallar el webhook
        }
    }
}
