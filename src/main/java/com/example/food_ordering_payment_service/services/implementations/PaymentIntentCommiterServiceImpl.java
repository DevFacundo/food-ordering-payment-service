package com.example.food_ordering_payment_service.services.implementations;

import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.enums.TransactionType;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import com.example.food_ordering_payment_service.repositories.PaymentIntentRepository;
import com.example.food_ordering_payment_service.services.PaymentIntentCommiterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Servicio dedicado a realizar el COMMIT inmediato de la actualización del PaymentIntent.
 * Usa REQUIRES_NEW para asegurar que esta operación (y solo esta)
 * complete la transacción de la BD antes de continuar.
 */
@Service
@RequiredArgsConstructor
public class PaymentIntentCommiterServiceImpl implements PaymentIntentCommiterService {

    private final PaymentIntentRepository paymentIntentRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW) // <--- CLAVE: FUERZA COMMIT INMEDIATO
    public PaymentIntent commitPaymentStatus(UUID paymentId, String status) {
        PaymentIntent intent = paymentIntentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("PaymentIntent not found for update."));

        // 1. Crear y adjuntar la transacción (AHORA EN T2, REQUIRES_NEW)
        PaymentTransaction transaction = PaymentTransaction.builder()
                .paymentIntent(intent)
                .type(TransactionType.CASH) // Asumido ya que se llama desde processCashPayment
                .status(TransactionStatus.APPROVED)
                .completedAt(Instant.now())
                .retryCount(0)
                .build();
        intent.addTransaction(transaction);

        // 2. Actualiza el estado (esto incrementa la versión optimista)
        intent.setStatus(PaymentIntentStatus.valueOf(status));

        // 3. Spring fuerza el COMMIT aquí, persistiendo el Intent y la nueva Transacción
        // y libera el bloqueo de la fila con el nuevo número de versión.
        return paymentIntentRepository.save(intent);
    }
}