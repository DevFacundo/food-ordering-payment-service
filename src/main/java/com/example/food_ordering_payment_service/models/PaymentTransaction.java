package com.example.food_ordering_payment_service.models;

import com.example.food_ordering_payment_service.enums.PaymentProvider;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * PaymentTransaction - Representa una transacción específica con un proveedor de pago
 * Un PaymentIntent puede tener múltiples transactions (reintentos, diferentes métodos)
 */
@Entity
@Table(name = "payment_transactions", indexes = {
        @Index(name = "idx_external_reference", columnList = "externalReference"),
        @Index(name = "idx_provider_payment_id", columnList = "providerPaymentId"),
        @Index(name = "idx_transaction_status", columnList = "status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true, exclude = "paymentIntent")
@ToString(callSuper = true, exclude = "paymentIntent")
public class PaymentTransaction extends BaseEntity {

    // ========== Relación con PaymentIntent ==========

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_intent_id", nullable = false)
    private PaymentIntent paymentIntent;

    // ========== Información de la Transacción ==========

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    private String externalReference;

    /**
     * ID de la preferencia en Mercado Pago (para QR)
     */
    private String providerPreferenceId;

    /**
     * ID del pago real en Mercado Pago
     */
    private String providerPaymentId;

    // ========== Datos de QR y Links ==========

    @Column(columnDefinition = "TEXT")
    private String qrData;

    @Column(length = 500)
    private String deepLink;

    // ========== Respuesta del Proveedor ==========

    @Column(columnDefinition = "TEXT")
    private String providerResponse;

    // ========== Información de Completado/Fallo ==========

    private Instant completedAt;

    @Column(columnDefinition = "TEXT")
    private String failureReason;

    /**
     * Para pagos en efectivo: email de quien confirmó
     */
    private String confirmedByEmail;

    // ========== Retry Information ==========

    @Column(nullable = false)
    @Builder.Default
    private Integer retryCount = 0;

    private Instant lastRetryAt;
}