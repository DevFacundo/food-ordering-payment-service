package com.example.food_ordering_payment_service.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "mercadopago")
public class MercadoPagoConfig {


    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    private String accessToken;
    private String publicKey;
    private String webhookSecret;
    private Integer expirationMinutes = 30;
    private Boolean sandbox = true;
}