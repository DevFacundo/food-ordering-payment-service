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

@Entity
@Table(name = "payment_transactions", indexes = {
        @Index(name = "idx_external_ref", columnList = "external_reference"),
        @Index(name = "idx_payment_intent", columnList = "payment_intent_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
public class PaymentTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_intent_id", nullable = false)
    private PaymentIntent paymentIntent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 3)
    private String currency;

    // ========== Mercado Pago Specific ==========
    @Column(name = "external_reference", length = 200)
    private String externalReference; // ID de MP

    @Column(name = "qr_data", columnDefinition = "TEXT")
    private String qrData; // QR Base64 o URL

    @Column(name = "deep_link", length = 500)
    private String deepLink; // URL para abrir app MP

    // ========== Cash Specific ==========
    @Column(name = "confirmed_by_user_id", length = 36)
    private UUID confirmedByUserId;

    @Column(name = "confirmed_by_email", length = 100)
    private String confirmedByEmail;

    // ========== Auditoría ==========
    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "provider_response", columnDefinition = "TEXT")
    private String providerResponse;
}