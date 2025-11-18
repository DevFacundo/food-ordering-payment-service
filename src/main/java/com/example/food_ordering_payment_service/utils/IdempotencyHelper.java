package com.example.food_ordering_payment_service.utils;

import java.util.List;
import java.util.UUID;

public class IdempotencyHelper {

    /**
     * Genera una clave única para evitar pagos duplicados
     * Formato: foodVenueId-mainPaymentId-hashOrders
     */
    public static String generateKey(UUID foodVenueId, UUID mainPaymentId, List<UUID> orderIds) {
        int ordersHash = orderIds != null ? orderIds.hashCode() : 0;
        return String.format("%s-%s-%d", foodVenueId, mainPaymentId, ordersHash);
    }

    /**
     * Para pagos en efectivo (timestamp para unicidad)
     */
    public static String generateCashKey(UUID foodVenueId, UUID mainPaymentId) {
        return String.format("%s-%s-CASH-%d", foodVenueId, mainPaymentId, System.currentTimeMillis());
    }
}