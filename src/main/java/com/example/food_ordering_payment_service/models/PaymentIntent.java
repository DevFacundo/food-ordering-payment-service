package com.example.food_ordering_payment_service.models;

import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "payment_intents", indexes = {
        @Index(name = "idx_idempotency_key", columnList = "idempotency_key"),
        @Index(name = "idx_food_venue", columnList = "food_venue_id"),
        @Index(name = "idx_main_payment", columnList = "main_payment_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
public class PaymentIntent extends BaseEntity {

    // ========== Contexto Multi-tenant ==========
    @Column(name = "food_venue_id", length = 36, nullable = false)
    private UUID foodVenueId;

    // ========== Relación con Food Ordering API ==========
    @Column(name = "main_payment_id", length = 36, nullable = false)
    private UUID mainPaymentId;

    @ElementCollection
    @CollectionTable(name = "payment_intent_orders", joinColumns = @JoinColumn(name = "payment_intent_id"))
    @Column(name = "order_id")
    @Builder.Default
    private List<UUID> orderIds = new ArrayList<>();

    // ========== Datos del Pago ==========
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 3, nullable = false)
    @Builder.Default
    private String currency = "ARS";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentIntentStatus status = PaymentIntentStatus.PENDING;

    // ========== Idempotencia ==========
    @Column(name = "idempotency_key", unique = true, nullable = false, length = 100)
    private String idempotencyKey;

    // ========== Usuario que inicia el pago ==========
    @Column(name = "user_id", length = 36)
    private UUID userId;

    @Column(name = "user_email", length = 100)
    private String userEmail;

    // ========== Contexto de la Mesa ==========
    @Column(name = "table_session_id", length = 36)
    private UUID tableSessionId;

    @Column(name = "participant_id", length = 36)
    private UUID participantId;

    // ========== Transacciones ==========
    @OneToMany(mappedBy = "paymentIntent", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PaymentTransaction> transactions = new ArrayList<>();

    // ========== Helper Methods ==========
    public void addTransaction(PaymentTransaction transaction) {
        transactions.add(transaction);
        transaction.setPaymentIntent(this);
    }
}