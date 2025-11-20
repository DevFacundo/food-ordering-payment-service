package com.example.food_ordering_payment_service.models;

import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.PaymentProvider;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
/**
 * PaymentIntent - Representa una intención de pago desde la API de food-ordering
 * Esta es la entidad principal que se comunica con el sistema externo
 */
@Entity
@Table(name = "payment_intents", indexes = {
        @Index(name = "idx_main_payment_id", columnList = "mainPaymentId"),
        @Index(name = "idx_food_venue_id", columnList = "foodVenueId"),
        @Index(name = "idx_idempotency_key", columnList = "idempotencyKey", unique = true),
        @Index(name = "idx_status", columnList = "status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class PaymentIntent extends BaseEntity {

    @ToString.Exclude
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, unique = true)
    private UUID mainPaymentId;

    @Column(unique = true, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentIntentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProvider provider;

    @ToString.Exclude
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private UUID foodVenueId;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    // ========== URLs de Callback ==========

    @Column(length = 500)
    private String successUrl;

    @Column(length = 500)
    private String failureUrl;

    @Column(length = 500)
    private String pendingUrl;

    // ========== Información del Pagador ==========

    private String payerEmail;
    private String payerName;

    // ========== Transacciones ==========

    /**
     * Relación con las transacciones (puede haber reintentos)
     */
    @OneToMany(mappedBy = "paymentIntent", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PaymentTransaction> transactions = new ArrayList<>();

    // ========== Métodos de Utilidad ==========

    public void addTransaction(PaymentTransaction transaction) {
        transactions.add(transaction);
        transaction.setPaymentIntent(this);
    }

    public PaymentTransaction getLatestTransaction() {
        return transactions.stream()
                .max((t1, t2) -> t1.getCreationDate().compareTo(t2.getCreationDate()))
                .orElse(null);
    }
}