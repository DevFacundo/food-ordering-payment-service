package com.example.food_ordering_payment_service.mappers;

import com.example.food_ordering_payment_service.dtos.request.CashPaymentRequest;
import com.example.food_ordering_payment_service.dtos.request.PaymentInitiationRequest;
import com.example.food_ordering_payment_service.dtos.response.CashPaymentResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentInitiationResponse;
import com.example.food_ordering_payment_service.dtos.response.PaymentStatusResponse;
import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    // ========== PaymentIntent Mappings ==========

    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "transactions", ignore = true)
    @Mapping(target = "idempotencyKey", ignore = true)
    @Mapping(target = "currency", defaultValue = "ARS")
    @Mapping(source = "mainPaymentId", target = "mainPaymentId")
    @Mapping(source = "amount", target = "amount")
    @Mapping(source = "provider", target = "provider")
    @Mapping(source = "foodVenueId", target = "foodVenueId")
    @Mapping(source = "successUrl", target = "successUrl")
    @Mapping(source = "failureUrl", target = "failureUrl")
    @Mapping(source = "pendingUrl", target = "pendingUrl")
    @Mapping(source = "payerEmail", target = "payerEmail")
    @Mapping(source = "payerName", target = "payerName")
    @Mapping(source = "metadata", target = "metadata")
    PaymentIntent toEntity(PaymentInitiationRequest request);

    @Mapping(target = "status", constant = "COMPLETED")
    @Mapping(target = "transactions", ignore = true)
    @Mapping(target = "idempotencyKey", ignore = true)
    @Mapping(target = "currency", defaultValue = "ARS")
    @Mapping(target = "provider", constant = "CASH")
    @Mapping(source = "mainPaymentId", target = "mainPaymentId")
    @Mapping(source = "amount", target = "amount")
    @Mapping(source = "foodVenueId", target = "foodVenueId")
    @Mapping(source = "metadata", target = "metadata")
    @Mapping(target = "successUrl", ignore = true)
    @Mapping(target = "failureUrl", ignore = true)
    @Mapping(target = "pendingUrl", ignore = true)
    @Mapping(target = "payerEmail", ignore = true)
    @Mapping(target = "payerName", ignore = true)
    PaymentIntent toEntity(CashPaymentRequest request);

    // ========== Response Mappings ==========

    @Mapping(source = "publicId", target = "paymentIntentId")
    @Mapping(source = "mainPaymentId", target = "mainPaymentId")
    @Mapping(source = "status", target = "status", qualifiedByName = "statusToString")
    @Mapping(source = "amount", target = "amount")
    @Mapping(source = "currency", target = "currency")
    @Mapping(source = ".", target = "qrData", qualifiedByName = "extractQrData")
    @Mapping(source = ".", target = "deepLink", qualifiedByName = "extractDeepLink")
    @Mapping(source = ".", target = "externalReference", qualifiedByName = "extractExternalRef")
    @Mapping(target = "expiresAt", expression = "java(calculateExpiration(paymentIntent))")
    PaymentInitiationResponse toInitiationResponse(PaymentIntent paymentIntent);

    @Mapping(source = "publicId", target = "paymentIntentId")
    @Mapping(source = "mainPaymentId", target = "mainPaymentId")
    @Mapping(source = "status", target = "status", qualifiedByName = "statusToString")
    @Mapping(source = "amount", target = "amount")
    @Mapping(source = "currency", target = "currency")
    @Mapping(source = ".", target = "completedAt", qualifiedByName = "extractCompletedAt")
    @Mapping(source = ".", target = "confirmedByEmail", qualifiedByName = "extractConfirmedBy")
    CashPaymentResponse toCashResponse(PaymentIntent paymentIntent);

    @Mapping(source = "publicId", target = "paymentIntentId")
    @Mapping(source = "mainPaymentId", target = "mainPaymentId")
    @Mapping(source = "status", target = "status", qualifiedByName = "statusToString")
    @Mapping(source = "provider", target = "provider", qualifiedByName = "providerToString")
    @Mapping(source = "amount", target = "amount")
    @Mapping(source = "currency", target = "currency")
    @Mapping(source = ".", target = "transactionStatus", qualifiedByName = "extractTransactionStatus")
    @Mapping(source = ".", target = "qrData", qualifiedByName = "extractQrData")
    @Mapping(source = ".", target = "deepLink", qualifiedByName = "extractDeepLink")
    @Mapping(source = ".", target = "completedAt", qualifiedByName = "extractCompletedAt")
    @Mapping(source = ".", target = "failureReason", qualifiedByName = "extractFailureReason")
    PaymentStatusResponse toStatusResponse(PaymentIntent paymentIntent);


    // ========== Helper Methods ==========

    @Named("statusToString")
    default String statusToString(PaymentIntentStatus status) {
        return status != null ? status.name() : null;
    }

    @Named("providerToString")
    default String providerToString(PaymentProvider provider) {
        return provider != null ? provider.name() : null;
    }

    @Named("extractQrData")
    default String extractQrData(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getQrData() != null)
                .findFirst()
                .map(PaymentTransaction::getQrData)
                .orElse(null);
    }

    @Named("extractDeepLink")
    default String extractDeepLink(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getDeepLink() != null)
                .findFirst()
                .map(PaymentTransaction::getDeepLink)
                .orElse(null);
    }

    @Named("extractExternalRef")
    default String extractExternalRef(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getExternalReference() != null)
                .findFirst()
                .map(PaymentTransaction::getExternalReference)
                .orElse(null);
    }

    @Named("extractTransactionStatus")
    default String extractTransactionStatus(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .findFirst()
                .map(t -> t.getStatus().name())
                .orElse(null);
    }

    @Named("extractCompletedAt")
    default java.time.Instant extractCompletedAt(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getCompletedAt() != null)
                .findFirst()
                .map(PaymentTransaction::getCompletedAt)
                .orElse(null);
    }

    @Named("extractFailureReason")
    default String extractFailureReason(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getFailureReason() != null)
                .findFirst()
                .map(PaymentTransaction::getFailureReason)
                .orElse(null);
    }

    @Named("extractConfirmedBy")
    default String extractConfirmedBy(PaymentIntent intent) {
        if (intent.getTransactions() == null || intent.getTransactions().isEmpty()) {
            return null;
        }
        return intent.getTransactions().stream()
                .filter(t -> t.getConfirmedByEmail() != null)
                .findFirst()
                .map(PaymentTransaction::getConfirmedByEmail)
                .orElse(null);
    }

    default java.time.Instant calculateExpiration(PaymentIntent intent) {
        if (intent.getCreationDate() != null) {
            return intent.getCreationDate().plusSeconds(30 * 60); // 30 minutos
        }
        return java.time.Instant.now().plusSeconds(30 * 60);
    }
}






