package com.example.food_ordering_payment_service.utils;

public class Constants {

    public static final String FOOD_ORDERING= "food-ordering-api.base-url";
    public static final String FOOD_ORDERING_SECRET= "food-ordering-api.internal-secret=";
    // Mercado Pago
    public static final String MP_PAYMENT_TYPE = "payment";
    public static final String MP_ACTION_UPDATED = "payment.updated";
    public static final int MP_QR_EXPIRATION_MINUTES = 30;

    // Timeouts
    public static final int WEBCLIENT_TIMEOUT_SECONDS = 10;
    public static final int MP_API_TIMEOUT_SECONDS = 15;

    // Retry
    public static final int MAX_WEBHOOK_RETRIES = 3;
    public static final int RETRY_DELAY_SECONDS = 5;

    // Messages
    public static final String MSG_PAYMENT_NOT_FOUND = "Pago no encontrado";
    public static final String MSG_PAYMENT_ALREADY_PROCESSED = "Pago ya procesado";
    public static final String MSG_INVALID_STATUS = "Estado de pago inválido";
    public static final String MSG_DUPLICATE_PAYMENT = "Pago duplicado detectado";

    private Constants() {
        throw new UnsupportedOperationException("Utility class");
    }
}
