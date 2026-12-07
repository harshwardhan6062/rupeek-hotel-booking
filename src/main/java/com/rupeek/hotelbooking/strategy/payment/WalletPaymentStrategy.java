package com.rupeek.hotelbooking.strategy.payment;

import com.rupeek.hotelbooking.exception.BadRequestException;
import com.rupeek.hotelbooking.gateway.GatewayResponse;
import com.rupeek.hotelbooking.gateway.PaymentGateway;
import java.math.BigDecimal;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WalletPaymentStrategy implements PaymentStrategy {

    private final PaymentGateway paymentGateway;

    @Override
    public String getPaymentMethod() {
        return "WALLET";
    }

    @Override
    public void validate(Map<String, String> details) {
        String walletId = details.get("walletId");
        if (walletId == null || !walletId.matches("[\\w\\-]+")) {
            throw new BadRequestException("details.walletId is required");
        }
    }

    @Override
    public GatewayResponse pay(Map<String, String> details, BigDecimal amount) {
        return paymentGateway.charge(getPaymentMethod(), details.get("walletId"), amount);
    }
}
