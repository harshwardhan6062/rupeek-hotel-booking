package com.rupeek.hotelbooking.strategy.payment;

import com.rupeek.hotelbooking.gateway.GatewayResponse;
import java.math.BigDecimal;
import java.util.Map;

/**
 * To add a payment method, implement this interface and register it as a Spring bean.
 */
public interface PaymentStrategy {
    String getPaymentMethod();

    /**
     * Validates the method specific details. Throws BadRequestException if they are invalid.
     */
    void validate(Map<String, String> details);

    GatewayResponse pay(Map<String, String> details, BigDecimal amount);
}
