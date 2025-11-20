package com.example.food_ordering_payment_service.services;
import java.util.Map;
public interface WebhookService {

    void processMercadoPagoWebhook(Map<String, Object> payload);

    boolean validateWebhookSignature(String signature, String payload);
}
