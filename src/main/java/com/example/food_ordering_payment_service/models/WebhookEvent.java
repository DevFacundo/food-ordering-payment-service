package com.example.food_ordering_payment_service.models;

import com.example.food_ordering_payment_service.enums.PaymentProvider;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
/**
 * WebhookEvent - Registra todos los webhooks recibidos de proveedores de pago
 * Permite idempotencia y debugging
 */
@Entity
@Table(name = "webhook_events", indexes = {
        @Index(name = "idx_external_event_id", columnList = "externalEventId", unique = true),
        @Index(name = "idx_processed", columnList = "processed"),
        @Index(name = "idx_event_type", columnList = "eventType")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class WebhookEvent extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String externalEventId;


    @Column(nullable = false)
    private String eventType;

    /**
     * Acción específica (ej: "payment.created", "payment.updated")
     */
    private String action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProvider provider;

    // ========== Contenido del Webhook ==========

    /**
     * Payload completo del webhook en JSON
     */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String payload;

    /**
     * Headers HTTP del webhook (útil para validación)
     */
    @Column(columnDefinition = "TEXT")
    private String headers;

    // ========== Estado del Procesamiento ==========

    @Column(nullable = false)
    @Builder.Default
    private Boolean processed = false;

    private Instant processedAt;

    @Column(columnDefinition = "TEXT")
    private String processingError;

    // ========== Retry Logic ==========

    @Column(nullable = false)
    @Builder.Default
    private Integer retryCount = 0;

    private Instant lastRetryAt;

    @Column(nullable = false)
    @Builder.Default
    private Integer maxRetries = 5;
}