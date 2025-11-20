package com.example.food_ordering_payment_service.repositories;

import com.example.food_ordering_payment_service.enums.TransactionStatus;
import com.example.food_ordering_payment_service.models.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByPublicIdAndDeletedFalse(UUID publicId);

    Optional<PaymentTransaction> findByExternalReferenceAndDeletedFalse(String externalReference);

    Optional<PaymentTransaction> findByProviderPaymentIdAndDeletedFalse(String providerPaymentId);

    List<PaymentTransaction> findByPaymentIntent_PublicIdAndDeletedFalse(UUID paymentIntentId);

    List<PaymentTransaction> findByStatusAndDeletedFalse(TransactionStatus status);
}