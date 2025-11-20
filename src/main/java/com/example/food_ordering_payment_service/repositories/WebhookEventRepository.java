package com.example.food_ordering_payment_service.repositories;

import com.example.food_ordering_payment_service.models.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    Optional<WebhookEvent> findByExternalEventIdAndDeletedFalse(String externalEventId);

    boolean existsByExternalEventIdAndDeletedFalse(String externalEventId);

    List<WebhookEvent> findByProcessedFalseAndRetryCountLessThanAndDeletedFalse(Integer maxRetries);

    List<WebhookEvent> findByCreationDateBeforeAndProcessedTrueAndDeletedFalse(Instant before);
}