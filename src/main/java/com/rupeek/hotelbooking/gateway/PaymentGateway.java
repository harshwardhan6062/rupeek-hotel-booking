package com.rupeek.hotelbooking.gateway;

import java.math.BigDecimal;

/**
 * Abstraction over the third party payment gateway.
 */
public interface PaymentGateway {
    GatewayResponse charge(String method, String instrument, BigDecimal amount);

    GatewayResponse refund(String transactionId, BigDecimal amount);
}
