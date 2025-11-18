package com.example.food_ordering_payment_service.repositories;

import com.example.food_ordering_payment_service.enums.PaymentIntentStatus;
import com.example.food_ordering_payment_service.models.PaymentIntent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentIntentRepository extends JpaRepository<PaymentIntent, UUID> {

    Optional<PaymentIntent> findByPublicIdAndDeletedFalse(UUID publicId);

    Optional<PaymentIntent> findByIdempotencyKeyAndDeletedFalse(String idempotencyKey);

    Optional<PaymentIntent> findByMainPaymentIdAndDeletedFalse(UUID mainPaymentId);

    List<PaymentIntent> findByFoodVenueIdAndStatusAndDeletedFalse(
            UUID foodVenueId,
            PaymentIntentStatus status
    );

    @Query("SELECT pi FROM PaymentIntent pi WHERE pi.status = :status " +
            "AND pi.creationDate < :expiredBefore AND pi.deleted = false")
    List<PaymentIntent> findExpiredPayments(
            @Param("status") PaymentIntentStatus status,
            @Param("expiredBefore") Instant expiredBefore
    );
}