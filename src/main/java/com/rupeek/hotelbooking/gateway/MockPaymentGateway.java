package com.rupeek.hotelbooking.gateway;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock gateway. Like real gateways' test modes, a few test instruments always get declined.
 */
@Slf4j
@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final Set<String> DECLINED_INSTRUMENTS = Set.of("4000000000000002", "fail@upi", "fail-wallet");

    @Override
    public GatewayResponse charge(String method, String instrument, BigDecimal amount) {
        log.info("Charging {} via {}", amount, method);
        if (DECLINED_INSTRUMENTS.contains(instrument)) {
            return new GatewayResponse(false, null, "Payment declined");
        }
        return new GatewayResponse(true, "TXN-" + UUID.randomUUID(), "Success");
    }

    @Override
    public GatewayResponse refund(String transactionId, BigDecimal amount) {
        log.info("Refunding {} for transaction {}", amount, transactionId);
        return new GatewayResponse(true, "RFND-" + UUID.randomUUID(), "Refunded");
    }
}
