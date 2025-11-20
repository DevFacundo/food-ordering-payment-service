package com.example.food_ordering_payment_service.adapters;

import com.example.food_ordering_payment_service.enums.PaymentProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory para obtener el adapter correcto según el proveedor
 */
@Component
@RequiredArgsConstructor
public class PaymentAdapterFactory {

    private final List<PaymentProviderAdapter> adapters;


    public PaymentProviderAdapter getAdapter(PaymentProvider provider) {
        return adapters.stream()
                .filter(adapter -> adapter.getProvider() == provider)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No adapter found for provider: " + provider));
    }


    public Map<PaymentProvider, PaymentProviderAdapter> getAllAdapters() {
        return adapters.stream()
                .collect(Collectors.toMap(
                        PaymentProviderAdapter::getProvider,
                        Function.identity()
                ));
    }
}






