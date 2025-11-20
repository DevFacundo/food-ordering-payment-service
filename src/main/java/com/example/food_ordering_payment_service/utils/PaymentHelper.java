package com.example.food_ordering_payment_service.utils;
//
//
//import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
//import com.example.food_ordering_payment_service.enums.TransactionStatus;
//
//public class PaymentHelper {
//
//    /**
//     * Mapea status de Mercado Pago a nuestro TransactionStatus
//     */
//    public static TransactionStatus mapMercadoPagoStatus(String mpStatus) {
//        return switch (mpStatus) {
//            case "approved" -> TransactionStatus.COMPLETED;
//            case "rejected", "cancelled" -> TransactionStatus.FAILED;
//            case "pending", "in_process", "in_mediation" -> TransactionStatus.PENDING;
//            default -> TransactionStatus.PENDING;
//        };
//    }
//
//    /**
//     * Mapea TransactionStatus a PaymentIntentStatus
//     */
//    public static PaymentIntentStatus toPaymentIntentStatus(TransactionStatus transactionStatus) {
//        return switch (transactionStatus) {
//            case COMPLETED -> PaymentIntentStatus.COMPLETED;
//            case FAILED, CANCELLED -> PaymentIntentStatus.FAILED;
//            case PENDING -> PaymentIntentStatus.PENDING;
//        };
//    }
//
//    /**
//     * Verifica si un pago puede ser modificado
//     */
//    public static boolean canModifyPayment(PaymentIntentStatus status) {
//        return status == PaymentIntentStatus.PENDING;
//    }
//}
