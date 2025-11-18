package com.example.food_ordering_payment_service.services;

import com.example.food_ordering_payment_service.config.MercadoPagoConfig;
import com.example.food_ordering_payment_service.dtos.response.MercadoPagoQrResponse;
import com.example.food_ordering_payment_service.exceptions.PaymentProviderException;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;


import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MercadoPagoQrService {

    private final MercadoPagoConfig mpConfig;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    private static final String MP_API_URL = "https://api.mercadopago.com/v1/payments";

    /**
     * Crea un pago QR/Deep Link con Mercado Pago
     * Usa API REST directamente (sin SDK)
     */
    public MercadoPagoQrResponse createQrPayment(PaymentIntent paymentIntent) {

        log.info("[MercadoPagoQrService] Creating QR payment for intent={}, amount={}",
                paymentIntent.getPublicId(), paymentIntent.getAmount());

        try {
            // Construir request body
            Map<String, Object> requestBody = buildRequestBody(paymentIntent);

            // Llamar a Mercado Pago API
            String responseJson = webClient.post()
                    .uri(MP_API_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + mpConfig.getAccessToken())
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            // Parsear respuesta
            JsonNode response = objectMapper.readTree(responseJson);

            log.info("[MercadoPagoQrService] Payment created: id={}, status={}",
                    response.get("id").asLong(), response.get("status").asText());

            // Extraer datos
            Long paymentId = response.get("id").asLong();
            String status = response.get("status").asText();

            // QR Code data (si existe)
            String qrData = null;
            if (response.has("point_of_interaction") &&
                    response.get("point_of_interaction").has("transaction_data")) {
                JsonNode transactionData = response.get("point_of_interaction").get("transaction_data");
                if (transactionData.has("qr_code")) {
                    qrData = transactionData.get("qr_code").asText();
                }
            }

            // Construir respuesta
            return MercadoPagoQrResponse.builder()
                    .paymentId(paymentId.toString())
                    .status(status)
                    .qrData(qrData)
                    .deepLink(generateDeepLink(paymentId))
                    .externalReference(paymentIntent.getPublicId().toString())
                    .build();

        } catch (Exception e) {
            log.error("[MercadoPagoQrService] Error creating QR payment: {}", e.getMessage(), e);
            throw new PaymentProviderException("Failed to create Mercado Pago QR payment", e);
        }
    }

    /**
     * Consulta el estado de un pago en Mercado Pago
     */
    public String getPaymentStatus(Long paymentId) {
        try {
            String url = MP_API_URL + "/" + paymentId;

            String responseJson = webClient.get()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + mpConfig.getAccessToken())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode response = objectMapper.readTree(responseJson);
            String status = response.get("status").asText();

            log.info("[MercadoPagoQrService] Payment status: id={}, status={}", paymentId, status);

            return status;

        } catch (Exception e) {
            log.error("[MercadoPagoQrService] Error getting payment status: {}", e.getMessage(), e);
            throw new PaymentProviderException("Failed to get payment status", e);
        }
    }

    // ========== Private Helpers ==========

    private Map<String, Object> buildRequestBody(PaymentIntent intent) {

        Map<String, Object> body = new HashMap<>();

        // Datos básicos
        body.put("transaction_amount", intent.getAmount());
        body.put("description", buildDescription(intent));
        body.put("payment_method_id", "pix"); // QR dinámico
        body.put("external_reference", intent.getPublicId().toString());

        // Payer
        Map<String, String> payer = new HashMap<>();
        payer.put("email", intent.getUserEmail() != null
                ? intent.getUserEmail()
                : "cliente@foodordering.com");
        body.put("payer", payer);

        // Metadata
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("food_venue_id", intent.getFoodVenueId().toString());
        metadata.put("payment_intent_id", intent.getPublicId().toString());
        metadata.put("table_session_id", intent.getTableSessionId() != null
                ? intent.getTableSessionId().toString() : "");
        metadata.put("order_count", intent.getOrderIds().size());
        body.put("metadata", metadata);

        return body;
    }

    private String buildDescription(PaymentIntent intent) {
        int orderCount = intent.getOrderIds().size();
        return String.format("Pedido%s - Mesa - Food Ordering",
                orderCount > 1 ? "s (" + orderCount + ")" : "");
    }

    private String generateDeepLink(Long paymentId) {
        // Deep link para abrir app de Mercado Pago
        return String.format("https://www.mercadopago.com.ar/payments/%d/review", paymentId);
    }

    // ========== Response DTO (Inner Class) ==========

//    @lombok.Data
//    @lombok.Builder
//    @lombok.NoArgsConstructor
//    @lombok.AllArgsConstructor
//    public static class MercadoPagoQrResponse {
//        private String paymentId;
//        private String status;
//        private String qrData;
//        private String deepLink;
//        private String externalReference;
//    }







//    private final MercadoPagoConfig mercadoPagoConfig;
//
//    /**
//     * Crea un QR de pago dinámico con Mercado Pago
//     * Retorna: QR data (base64 o URL) y Deep Link
//     */
//    public MercadoPagoQrResponse createQrPayment(PaymentIntent paymentIntent) {
//
//        log.info("[MercadoPagoQrService] Creating QR payment for intent={}, amount={}",
//                paymentIntent.getPublicId(), paymentIntent.getAmount());
//
//        try {
//            // Configurar access token
//            MercadoPagoConfig.setAccessToken(mpConfig.getAccessToken());
//
//            // Crear request
//            PaymentCreateRequest request = buildPaymentRequest(paymentIntent);
//
//            // Llamar a MP API
//            PaymentClient client = new PaymentClient();
//            Payment payment = client.create(request);
//
//            log.info("[MercadoPagoQrService] Payment created: id={}, status={}",
//                    payment.getId(), payment.getStatus());
//
//            // Construir respuesta
//            return MercadoPagoQrResponse.builder()
//                    .paymentId(payment.getId().toString())
//                    .status(payment.getStatus())
//                    .qrData(payment.getPointOfInteraction() != null &&
//                            payment.getPointOfInteraction().getTransactionData() != null
//                            ? payment.getPointOfInteraction().getTransactionData().getQrCode()
//                            : null)
//                    .deepLink(generateDeepLink(payment.getId()))
//                    .externalReference(paymentIntent.getPublicId().toString())
//                    .build();
//
//        } catch (Exception e) {
//            log.error("[MercadoPagoQrService] Error creating QR payment: {}", e.getMessage(), e);
//            throw new PaymentProviderException("Failed to create Mercado Pago QR payment", e);
//        }
//    }
//
//    /**
//     * Consulta el estado de un pago en Mercado Pago
//     */
//    public String getPaymentStatus(Long paymentId) {
//        try {
//            MercadoPagoConfig.setAccessToken(mpConfig.getAccessToken());
//
//            PaymentClient client = new PaymentClient();
//            Payment payment = client.get(paymentId);
//
//            log.info("[MercadoPagoQrService] Payment status: id={}, status={}",
//                    paymentId, payment.getStatus());
//
//            return payment.getStatus();
//
//        } catch (Exception e) {
//            log.error("[MercadoPagoQrService] Error getting payment status: {}", e.getMessage(), e);
//            throw new PaymentProviderException("Failed to get payment status", e);
//        }
//    }
//
//    // ========== Private Helpers ==========
//
//    private PaymentCreateRequest buildPaymentRequest(PaymentIntent intent) {
//
//        // Payer info
//        PaymentPayerRequest payer = PaymentPayerRequest.builder()
//                .email(intent.getUserEmail() != null ? intent.getUserEmail() : "cliente@foodordering.com")
//                .build();
//
//        // Metadata
//        Map<String, Object> metadata = new HashMap<>();
//        metadata.put("food_venue_id", intent.getFoodVenueId().toString());
//        metadata.put("payment_intent_id", intent.getPublicId().toString());
//        metadata.put("table_session_id", intent.getTableSessionId() != null
//                ? intent.getTableSessionId().toString() : "");
//        metadata.put("order_count", intent.getOrderIds().size());
//
//        return PaymentCreateRequest.builder()
//                .transactionAmount(intent.getAmount())
//                .description(buildDescription(intent))
//                .paymentMethodId("pix") // Para QR dinámico
//                .payer(payer)
//                .externalReference(intent.getPublicId().toString())
//                .metadata(metadata)
//                .build();
//    }
//
//    private String buildDescription(PaymentIntent intent) {
//        int orderCount = intent.getOrderIds().size();
//        return String.format("Pedido%s - Mesa - Food Ordering",
//                orderCount > 1 ? "s (" + orderCount + ")" : "");
//    }
//
//    private String generateDeepLink(Long paymentId) {
//        // Deep link para abrir app de Mercado Pago
//        return String.format("https://www.mercadopago.com.ar/payments/%d/review", paymentId);
//    }

}
