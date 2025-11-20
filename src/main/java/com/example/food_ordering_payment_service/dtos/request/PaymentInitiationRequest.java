    package com.example.food_ordering_payment_service.dtos.request;

    import com.example.food_ordering_payment_service.enums.PaymentProvider;
    import jakarta.validation.constraints.NotEmpty;
    import jakarta.validation.constraints.NotNull;
    import jakarta.validation.constraints.Positive;
    import lombok.AllArgsConstructor;
    import lombok.Builder;
    import lombok.Data;
    import lombok.NoArgsConstructor;

    import java.math.BigDecimal;
    import java.util.List;
    import java.util.UUID;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public class PaymentInitiationRequest {

        @NotNull(message = "foodVenueId es obligatorio")
        private UUID foodVenueId;

        @NotNull(message = "mainPaymentId es obligatorio")
        private UUID mainPaymentId;

        @NotNull(message = "Provider is required")
        private PaymentProvider provider;

        @NotNull(message = "amount es obligatorio")
        @Positive(message = "amount debe ser positivo")
        private BigDecimal amount;

        private String currency; // Opcional, default ARS

        // URLs de callback (obligatorias para Mercado Pago)
        private String successUrl;
        private String failureUrl;
        private String pendingUrl;

        // Info del pagador (opcional pero recomendado)
        private String payerEmail;
        private String payerName;

        // Metadata opcional en formato JSON
        private String metadata;

        // Clave de idempotencia (opcional)
        private String idempotencyKey;
    }