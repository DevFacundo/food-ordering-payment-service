package com.example.food_ordering_payment_service.adapters;

import com.example.food_ordering_payment_service.config.MercadoPagoConfig;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.enums.TransactionType;
import com.example.food_ordering_payment_service.exceptions.PaymentProviderException;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.*;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;



@Slf4j
@Component
@RequiredArgsConstructor
public class MercadoPagoAdapter implements PaymentProviderAdapter{


    private final MercadoPagoConfig mercadoPagoConfig;
    private final PaymentIntentRepository paymentIntentRepository;
    private final FoodOrderingApiClient foodOrderingApiClient;
    private final ObjectMapper objectMapper;

    /**
     * Valida si una cadena es una URL no nula, no vacía y que incluye un esquema HTTP(S)
     * requerido por la API de Mercado Pago para los back_urls.
     * @param url La cadena a validar.
     * @return true si es una URL con esquema válido, false en caso contrario.
     */
    private boolean isValidUrl(String url) {
        return url != null &&
                !url.trim().isEmpty() &&
                (url.trim().startsWith("http://") || url.trim().startsWith("https://"));
    }


    @Override
    public PaymentInitiationResponse createPaymentIntent(PaymentIntent paymentIntent) {
        try {
            log.info("🔵 [MercadoPago] Creating preference for: {}", paymentIntent.getMainPaymentId());

            log.info("🔍 [DEBUG] Webhook URL from config: {}", mercadoPagoConfig.getWebhookUrl());

            log.info("🔍 [DEBUG] Access Token: {}", mercadoPagoConfig.getAccessToken() != null ? "CONFIGURED" : "NULL");

            com.mercadopago.MercadoPagoConfig.setAccessToken(mercadoPagoConfig.getAccessToken());
            PreferenceClient client = new PreferenceClient();

            // Item del pago
            PreferenceItemRequest item = PreferenceItemRequest.builder()
                    .title("Pago de consumo")
                    .description("Venue: " + paymentIntent.getFoodVenueId())
                    .quantity(1)
                    .currencyId(paymentIntent.getCurrency())
                    .unitPrice(paymentIntent.getAmount())
                    .build();

            // Payer
            PreferencePayerRequest.PreferencePayerRequestBuilder payerBuilder =
                    PreferencePayerRequest.builder()
                            .email(paymentIntent.getPayerEmail() != null ?
                                    paymentIntent.getPayerEmail() : "customer@restaurant.com");

            if (paymentIntent.getPayerName() != null) {
                String[] names = paymentIntent.getPayerName().split(" ", 2);
                payerBuilder.name(names[0]);
                if (names.length > 1) {
                    payerBuilder.surname(names[1]);
                }
            }

            // Build preference request
            PreferenceRequest.PreferenceRequestBuilder preferenceBuilder = PreferenceRequest.builder()
                    .items(List.of(item))
                    .payer(payerBuilder.build())
                    .externalReference(paymentIntent.getMainPaymentId().toString())
                    .statementDescriptor("PAYMENT-GW")
                    .expires(true)
                    .expirationDateTo(OffsetDateTime.now().plusMinutes(mercadoPagoConfig.getExpirationMinutes()));

            // =========================================================================
            // LÓGICA DE CALLBACKS Y AUTO_RETURN (FIX para el error 400)
            // Usa la nueva validación robusta (isValidUrl)
            boolean hasValidBackUrls = isValidUrl(paymentIntent.getSuccessUrl()) &&
                    isValidUrl(paymentIntent.getFailureUrl()) &&
                    isValidUrl(paymentIntent.getPendingUrl());

            // --- Log de Depuración para ver los valores de entrada (Ahora con INFO) ---
            log.info("🔍 [MercadoPago] Debug URLs: success='{}', failure='{}', pending='{}'. hasValidBackUrls={}",
                    paymentIntent.getSuccessUrl(),
                    paymentIntent.getFailureUrl(),
                    paymentIntent.getPendingUrl(),
                    hasValidBackUrls);
            // ---------------------------------------------------------

            if (hasValidBackUrls) {
                log.info("✅ [MercadoPago] Setting up backUrls and autoReturn.");
                preferenceBuilder.backUrls(PreferenceBackUrlsRequest.builder()
                                .success(paymentIntent.getSuccessUrl())
                                .failure(paymentIntent.getFailureUrl())
                                .pending(paymentIntent.getPendingUrl())
                                .build())
                        .autoReturn("approved");
            } else {
                // Si la validación falla (incluso por falta de http/https), NO se envían las URLs ni el auto_return
                log.warn("⚠️ [MercadoPago] Not setting up backUrls/autoReturn. One or more callback URLs were missing or invalid (missing http/https?).");
            }
            // =========================================================================

            // Metadata
            if (paymentIntent.getMetadata() != null) {
                try {
                    Map<String, Object> metadata = objectMapper.readValue(
                            paymentIntent.getMetadata(), Map.class);
                    preferenceBuilder.metadata(metadata);
                } catch (Exception e) {
                    log.warn("Failed to parse metadata", e);
                }
            }

            // Webhook URL
            if (mercadoPagoConfig.getWebhookUrl() != null) {
                log.info("🔗 [MercadoPago] Setting notification URL: {}", mercadoPagoConfig.getWebhookUrl());
                preferenceBuilder.notificationUrl(mercadoPagoConfig.getWebhookUrl());
            }

            // Crear preference
            Preference preference = client.create(preferenceBuilder.build());

            log.info("✅ [MercadoPago] Preference created: {}", preference.getId());

            // Crear transacción local
            PaymentTransaction transaction = PaymentTransaction.builder()
                    .paymentIntent(paymentIntent)
                    .type(TransactionType.MERCADO_PAGO_QR)
                    .status(TransactionStatus.CREATED)
                    .externalReference(paymentIntent.getMainPaymentId().toString())
                    .providerPreferenceId(preference.getId())
                    .qrData(preference.getId())
                    .deepLink(Boolean.TRUE.equals(mercadoPagoConfig.getSandbox()) ?
                            preference.getSandboxInitPoint() : preference.getInitPoint())
                    .providerResponse(objectMapper.writeValueAsString(preference))
                    .retryCount(0)
                    .build();

            paymentIntent.addTransaction(transaction);
            paymentIntent.setStatus(PaymentIntentStatus.PENDING);
            paymentIntentRepository.save(paymentIntent);

            return PaymentInitiationResponse.builder()
                    .paymentIntentId(paymentIntent.getPublicId())
                    .mainPaymentId(paymentIntent.getMainPaymentId())
                    .status(paymentIntent.getStatus().name())
                    .amount(paymentIntent.getAmount())
                    .currency(paymentIntent.getCurrency())
                    .qrData(preference.getId())
                    .deepLink(transaction.getDeepLink())
                    .externalReference(preference.getExternalReference())
                    .expiresAt(preference.getExpirationDateTo().toInstant())
                    .build();

        } catch (MPApiException apiException) {
            // --- MANEJO DE ERRORES MEJORADO: CAPTURA DE CUERPO DE RESPUESTA ---
            log.error("❌ [MercadoPago] Error al crear preferencia. Status: {}", apiException.getApiResponse().getStatusCode());

            String responseBody = apiException.getApiResponse().getContent();

            // Loguear el cuerpo completo de la respuesta JSON para identificar el error de validación.
            log.error("❌ [MercadoPago] Cuerpo de la respuesta de error de Mercado Pago (CRÍTICO): {}", responseBody);

            String userMessage = String.format(
                    "Error al crear preferencia en Mercado Pago (Status %d). Revise el log 'Cuerpo de la respuesta de error de Mercado Pago' para detalles.",
                    apiException.getApiResponse().getStatusCode()
            );
            throw new PaymentProviderException(userMessage, apiException);

        } catch (MPException e) {
            // Este catch maneja errores de red, deserialización, etc.
            log.error("❌ [MercadoPago] Error de SDK (No API) al crear preferencia: {}", e.getMessage(), e);
            throw new PaymentProviderException("Error de comunicación o SDK con Mercado Pago.", e);
        } catch (Exception e) {
            log.error("❌ [MercadoPago] Unexpected error", e);
            throw new PaymentProviderException("Error inesperado", e);
        }
    }

    @Override
    public void updatePaymentStatus(String providerPaymentId) {
        try {
            log.info("🔄 [MercadoPago] Updating status for payment: {}", providerPaymentId);

            com.mercadopago.MercadoPagoConfig.setAccessToken(mercadoPagoConfig.getAccessToken());
            PaymentClient paymentClient = new PaymentClient();
            Payment mpPayment = paymentClient.get(Long.parseLong(providerPaymentId));

            String externalRef = mpPayment.getExternalReference();
            if (externalRef == null) {
                log.warn("Payment without external reference: {}", providerPaymentId);
                return;
            }

            PaymentIntent paymentIntent = paymentIntentRepository
                    .findByMainPaymentIdAndDeletedFalse(java.util.UUID.fromString(externalRef))
                    .orElseThrow(() -> new RuntimeException("PaymentIntent not found"));

            PaymentTransaction transaction = paymentIntent.getLatestTransaction();
            if (transaction == null) {
                log.warn("No transaction found");
                return;
            }

            // Mapear estado
            TransactionStatus newStatus = mapMercadoPagoStatus(mpPayment.getStatus());
            transaction.setStatus(newStatus);
            transaction.setProviderPaymentId(providerPaymentId);
            transaction.setProviderResponse(objectMapper.writeValueAsString(mpPayment));

            if (newStatus == TransactionStatus.APPROVED ||
                    newStatus == TransactionStatus.REJECTED ||
                    newStatus == TransactionStatus.CANCELLED) {
                transaction.setCompletedAt(Instant.now());
            }

            // Actualizar PaymentIntent
            PaymentIntentStatus intentStatus = mapToIntentStatus(newStatus);
            paymentIntent.setStatus(intentStatus);

            paymentIntentRepository.save(paymentIntent);

            // Notificar a Food Ordering
            String apiStatus = mapToFoodOrderingStatus(intentStatus);
            foodOrderingApiClient.notifyPaymentStatusChange(
                    paymentIntent.getMainPaymentId(), apiStatus);

            log.info("✅ [MercadoPago] Status updated: {}", newStatus);
        }
//        } catch (MPException | MPApiException e) {
//            log.error("❌ [MercadoPago] Error updating status", e);
//            throw new PaymentProviderException("Error al actualizar estado", e);
            catch (MPException | MPApiException apiException) {
                log.error("❌ [MercadoPago] API Error updating status");
                log.error("Status Code: {}", apiException.getCause());
                log.error("API Response: {}", apiException.getMessage());
                throw new PaymentProviderException("Error al actualizar estado", apiException);
        } catch (Exception e) {
            log.error("❌ [MercadoPago] Unexpected error", e);
            throw new PaymentProviderException("Error inesperado", e);
        }
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.MERCADO_PAGO;
    }

    @Override
    public boolean supportsRealTimeProcessing() {
        return true; // MP procesa en tiempo real
    }

    // === MAPPERS ===

    private TransactionStatus mapMercadoPagoStatus(String mpStatus) {
        return switch (mpStatus) {
            case "approved" -> TransactionStatus.APPROVED;
            case "pending", "in_process", "in_mediation" -> TransactionStatus.PENDING;
            case "rejected" -> TransactionStatus.REJECTED;
            case "cancelled" -> TransactionStatus.CANCELLED;
            case "refunded", "charged_back" -> TransactionStatus.REFUNDED;
            default -> TransactionStatus.PROCESSING;
        };
    }

    private PaymentIntentStatus mapToIntentStatus(TransactionStatus transactionStatus) {
        return switch (transactionStatus) {
            case APPROVED -> PaymentIntentStatus.APPROVED;
            case PENDING, PROCESSING -> PaymentIntentStatus.PENDING;
            case REJECTED -> PaymentIntentStatus.REJECTED;
            case CANCELLED -> PaymentIntentStatus.CANCELLED;
            case REFUNDED -> PaymentIntentStatus.REFUNDED;
            case EXPIRED -> PaymentIntentStatus.EXPIRED;
            case FAILED -> PaymentIntentStatus.REJECTED;
            default -> PaymentIntentStatus.PROCESSING;
        };
    }

    private String mapToFoodOrderingStatus(PaymentIntentStatus status) {
        return switch (status) {
            case APPROVED, COMPLETED -> "COMPLETED";
            case REJECTED, CANCELLED, EXPIRED -> "CANCELLED";
            default -> "PENDING";
        };
    }

//    @Override
//    public void updatePaymentStatus(String providerPaymentId) {
//        try {
//            log.info("🔄 [MercadoPago] Updating status for payment: {}", providerPaymentId);
//
//            // El providerPaymentId en realidad es el mainPaymentId (UUID)
//            // Buscar directamente en nuestra BD por ese UUID
//            PaymentIntent paymentIntent = paymentIntentRepository
//                    .findByMainPaymentIdAndDeletedFalse(java.util.UUID.fromString(providerPaymentId))
//                    .orElseThrow(() -> new RuntimeException("PaymentIntent not found"));
//
//            PaymentTransaction transaction = paymentIntent.getLatestTransaction();
//            if (transaction == null) {
//                log.warn("No transaction found");
//                return;
//            }
//
//            // Actualizar a APPROVED (el pago se hizo exitosamente)
//            transaction.setStatus(TransactionStatus.APPROVED);
//            transaction.setCompletedAt(Instant.now());
//
//            paymentIntent.setStatus(PaymentIntentStatus.APPROVED);
//            paymentIntentRepository.save(paymentIntent);
//
//            // Notificar a Food Ordering
//            foodOrderingApiClient.notifyPaymentStatusChange(
//                    paymentIntent.getMainPaymentId(), "COMPLETED");
//
//            log.info("✅ [MercadoPago] Status updated to APPROVED");
//
//        } catch (Exception e) {
//            log.error("❌ [MercadoPago] Unexpected error", e);
//            throw new PaymentProviderException("Error inesperado", e);
//        }
//    }











//    private final MercadoPagoConfig mercadoPagoConfig;
//    private final PaymentIntentRepository paymentIntentRepository;
//    private final FoodOrderingApiClient foodOrderingApiClient;
//    private final ObjectMapper objectMapper;
//
//    @Override
//    public PaymentInitiationResponse createPaymentIntent(PaymentIntent paymentIntent) {
//        try {
//            log.info("🔵 [MercadoPago] Creating preference for: {}", paymentIntent.getMainPaymentId());
//
//            com.mercadopago.MercadoPagoConfig.setAccessToken(mercadoPagoConfig.getAccessToken());
//            PreferenceClient client = new PreferenceClient();
//
//            // Item del pago
//            PreferenceItemRequest item = PreferenceItemRequest.builder()
//                    .title("Pago de consumo")
//                    .description("Venue: " + paymentIntent.getFoodVenueId())
//                    .quantity(1)
//                    .currencyId(paymentIntent.getCurrency())
//                    .unitPrice(paymentIntent.getAmount())
//                    .build();
//
//            // Payer
//            PreferencePayerRequest.PreferencePayerRequestBuilder payerBuilder =
//                    PreferencePayerRequest.builder()
//                            .email(paymentIntent.getPayerEmail() != null ?
//                                    paymentIntent.getPayerEmail() : "customer@restaurant.com");
//
//            if (paymentIntent.getPayerName() != null) {
//                String[] names = paymentIntent.getPayerName().split(" ", 2);
//                payerBuilder.name(names[0]);
//                if (names.length > 1) {
//                    payerBuilder.surname(names[1]);
//                }
//            }
//
//            // Build preference request
//            PreferenceRequest.PreferenceRequestBuilder preferenceBuilder = PreferenceRequest.builder()
//                    .items(List.of(item))
//                    .payer(payerBuilder.build())
//                    .externalReference(paymentIntent.getMainPaymentId().toString())
//                    .statementDescriptor("PAYMENT-GW")
//                    .expires(true)
//                    .expirationDateTo(OffsetDateTime.now().plusMinutes(mercadoPagoConfig.getExpirationMinutes()));
//
//            // URLs de callback
//            if (paymentIntent.getSuccessUrl() != null) {
//                preferenceBuilder.backUrls(PreferenceBackUrlsRequest.builder()
//                                .success(paymentIntent.getSuccessUrl())
//                                .failure(paymentIntent.getFailureUrl())
//                                .pending(paymentIntent.getPendingUrl())
//                                .build())
//                        .autoReturn("approved");
//            }
//
//            // Metadata
//            if (paymentIntent.getMetadata() != null) {
//                try {
//                    Map<String, Object> metadata = objectMapper.readValue(
//                            paymentIntent.getMetadata(), Map.class);
//                    preferenceBuilder.metadata(metadata);
//                } catch (Exception e) {
//                    log.warn("Failed to parse metadata", e);
//                }
//            }
//
//            // Webhook URL
//            if (mercadoPagoConfig.getWebhookUrl() != null) {
//                preferenceBuilder.notificationUrl(mercadoPagoConfig.getWebhookUrl());
//            }
//
//            // Crear preference
//            Preference preference = client.create(preferenceBuilder.build());
//
//            log.info("✅ [MercadoPago] Preference created: {}", preference.getId());
//
//            // Crear transacción local
//            PaymentTransaction transaction = PaymentTransaction.builder()
//                    .paymentIntent(paymentIntent)
//                    .type(TransactionType.MERCADO_PAGO_QR)
//                    .status(TransactionStatus.CREATED)
//                    .externalReference(paymentIntent.getMainPaymentId().toString())
//                    .providerPreferenceId(preference.getId())
//                    .qrData(preference.getId())
//                    .deepLink(Boolean.TRUE.equals(mercadoPagoConfig.getSandbox()) ?
//                            preference.getSandboxInitPoint() : preference.getInitPoint())
//                    .providerResponse(objectMapper.writeValueAsString(preference))
//                    .retryCount(0)
//                    .build();
//
//            paymentIntent.addTransaction(transaction);
//            paymentIntent.setStatus(PaymentIntentStatus.PENDING);
//            paymentIntentRepository.save(paymentIntent);
//
//            return PaymentInitiationResponse.builder()
//                    .paymentIntentId(paymentIntent.getPublicId())
//                    .mainPaymentId(paymentIntent.getMainPaymentId())
//                    .status(paymentIntent.getStatus().name())
//                    .amount(paymentIntent.getAmount())
//                    .currency(paymentIntent.getCurrency())
//                    .qrData(preference.getId())
//                    .deepLink(transaction.getDeepLink())
//                    .externalReference(preference.getExternalReference())
//                    .expiresAt(preference.getExpirationDateTo().toInstant())
//                    .build();
//
//        }
//        catch (MPApiException apiException) {
//            // --- MANEJO DE ERRORES MEJORADO: CAPTURA DE CUERPO DE RESPUESTA ---
//            log.error("❌ [MercadoPago] Error al crear preferencia. Status: {}", apiException.getApiResponse().getStatusCode());
//
//            String responseBody = apiException.getApiResponse().getContent();
//
//            // Loguear el cuerpo completo de la respuesta JSON para identificar el error de validación.
//            log.error("❌ [MercadoPago] Cuerpo de la respuesta de error de Mercado Pago (CRÍTICO): {}", responseBody);
//
//            String userMessage = String.format(
//                    "Error al crear preferencia en Mercado Pago (Status %d). Revise el log 'Cuerpo de la respuesta de error de Mercado Pago' para detalles.",
//                    apiException.getApiResponse().getStatusCode()
//            );
//            throw new PaymentProviderException(userMessage, apiException);
//
//        } catch (MPException e) {
//            // Este catch maneja errores de red, deserialización, etc.
//            log.error("❌ [MercadoPago] Error de SDK (No API) al crear preferencia: {}", e.getMessage(), e);
//            throw new PaymentProviderException("Error de comunicación o SDK con Mercado Pago.", e);
//        } catch (Exception e) {
//            log.error("❌ [MercadoPago] Unexpected error", e);
//            throw new PaymentProviderException("Error inesperado", e);
//        }
//    }
//
//    @Override
//    public void updatePaymentStatus(String providerPaymentId) {
//        try {
//            log.info("🔄 [MercadoPago] Updating status for payment: {}", providerPaymentId);
//
//            PaymentClient paymentClient = new PaymentClient();
//            Payment mpPayment = paymentClient.get(Long.parseLong(providerPaymentId));
//
//            String externalRef = mpPayment.getExternalReference();
//            if (externalRef == null) {
//                log.warn("Payment without external reference: {}", providerPaymentId);
//                return;
//            }
//
//            PaymentIntent paymentIntent = paymentIntentRepository
//                    .findByMainPaymentIdAndDeletedFalse(java.util.UUID.fromString(externalRef))
//                    .orElseThrow(() -> new RuntimeException("PaymentIntent not found"));
//
//            PaymentTransaction transaction = paymentIntent.getLatestTransaction();
//            if (transaction == null) {
//                log.warn("No transaction found");
//                return;
//            }
//
//            // Mapear estado
//            TransactionStatus newStatus = mapMercadoPagoStatus(mpPayment.getStatus());
//            transaction.setStatus(newStatus);
//            transaction.setProviderPaymentId(providerPaymentId);
//            transaction.setProviderResponse(objectMapper.writeValueAsString(mpPayment));
//
//            if (newStatus == TransactionStatus.APPROVED ||
//                    newStatus == TransactionStatus.REJECTED ||
//                    newStatus == TransactionStatus.CANCELLED) {
//                transaction.setCompletedAt(Instant.now());
//            }
//
//            // Actualizar PaymentIntent
//            PaymentIntentStatus intentStatus = mapToIntentStatus(newStatus);
//            paymentIntent.setStatus(intentStatus);
//
//            paymentIntentRepository.save(paymentIntent);
//
//            // Notificar a Food Ordering
//            String apiStatus = mapToFoodOrderingStatus(intentStatus);
//            foodOrderingApiClient.notifyPaymentStatusChange(
//                    paymentIntent.getMainPaymentId(), apiStatus);
//
//            log.info("✅ [MercadoPago] Status updated: {}", newStatus);
//
//        } catch (MPException | MPApiException e) {
//            log.error("❌ [MercadoPago] Error updating status", e);
//            throw new PaymentProviderException("Error al actualizar estado", e);
//        } catch (Exception e) {
//            log.error("❌ [MercadoPago] Unexpected error", e);
//            throw new PaymentProviderException("Error inesperado", e);
//        }
//    }
//
//    @Override
//    public PaymentProvider getProvider() {
//        return PaymentProvider.MERCADO_PAGO;
//    }
//
//    @Override
//    public boolean supportsRealTimeProcessing() {
//        return true; // MP procesa en tiempo real
//    }
//
//    // === MAPPERS ===
//
//    private TransactionStatus mapMercadoPagoStatus(String mpStatus) {
//        return switch (mpStatus) {
//            case "approved" -> TransactionStatus.APPROVED;
//            case "pending", "in_process", "in_mediation" -> TransactionStatus.PENDING;
//            case "rejected" -> TransactionStatus.REJECTED;
//            case "cancelled" -> TransactionStatus.CANCELLED;
//            case "refunded", "charged_back" -> TransactionStatus.REFUNDED;
//            default -> TransactionStatus.PROCESSING;
//        };
//    }
//
//    private PaymentIntentStatus mapToIntentStatus(TransactionStatus transactionStatus) {
//        return switch (transactionStatus) {
//            case APPROVED -> PaymentIntentStatus.APPROVED;
//            case PENDING, PROCESSING -> PaymentIntentStatus.PENDING;
//            case REJECTED -> PaymentIntentStatus.REJECTED;
//            case CANCELLED -> PaymentIntentStatus.CANCELLED;
//            case REFUNDED -> PaymentIntentStatus.REFUNDED;
//            case EXPIRED -> PaymentIntentStatus.EXPIRED;
//            case FAILED -> PaymentIntentStatus.REJECTED;
//            default -> PaymentIntentStatus.PROCESSING;
//        };
//    }
//
//    private String mapToFoodOrderingStatus(PaymentIntentStatus status) {
//        return switch (status) {
//            case APPROVED, COMPLETED -> "COMPLETED";
//            case REJECTED, CANCELLED, EXPIRED -> "CANCELLED";
//            default -> "PENDING";
//        };
//    }
//

}
