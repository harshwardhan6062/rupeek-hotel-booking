package com.rupeek.hotelbooking.strategy.payment;

import com.rupeek.hotelbooking.exception.BadRequestException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PaymentStrategyFactory {

    private final Map<String, PaymentStrategy> strategies = new HashMap<>();

    public PaymentStrategyFactory(List<PaymentStrategy> paymentStrategies) {
        for (PaymentStrategy strategy : paymentStrategies) {
            String method = strategy.getPaymentMethod().toUpperCase();
            if (strategies.put(method, strategy) != null) {
                throw new IllegalStateException("Duplicate payment strategy for method " + method);
            }
        }
    }

    public PaymentStrategy getStrategy(String method) {
        PaymentStrategy strategy = method == null ? null : strategies.get(method.trim().toUpperCase());
        if (strategy == null) {
            throw new BadRequestException("Unsupported payment method: " + method + ". Supported: " + strategies.keySet());
        }
        return strategy;
    }
}
