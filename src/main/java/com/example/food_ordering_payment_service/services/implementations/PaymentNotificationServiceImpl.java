package com.example.food_ordering_payment_service.services.implementations;

import com.example.food_ordering_payment_service.services.FoodOrderingApiClient;
import com.example.food_ordering_payment_service.services.PaymentNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentNotificationServiceImpl implements PaymentNotificationService {

    private final FoodOrderingApiClient foodOrderingApiClient;

    /**
     * Notifica a la Food Ordering API. Esta operación se ejecuta SIN una transacción
     * de base de datos activa para evitar mantener el hilo bloqueado y la transacción
     * abierta durante un WebClient.block() potencialmente lento.
     *
     * @param mainPaymentId ID del pago
     * @param newStatus Nuevo estado
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Async
    public void notifyPaymentStatus(UUID mainPaymentId, String newStatus) {
        log.debug("[NotificationService] Executing external notification for Payment: {}, Status: {}",
                mainPaymentId, newStatus);

        // Esta es la llamada bloqueante que ahora se hace fuera del scope transaccional principal.
        foodOrderingApiClient.notifyPaymentStatusChange(mainPaymentId, newStatus);
    }
}