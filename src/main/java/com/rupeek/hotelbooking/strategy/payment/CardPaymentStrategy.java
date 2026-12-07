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
public class CardPaymentStrategy implements PaymentStrategy {

    private final PaymentGateway paymentGateway;

    @Override
    public String getPaymentMethod() {
        return "CARD";
    }

    @Override
    public void validate(Map<String, String> details) {
        String cardNumber = details.get("cardNumber");
        if (cardNumber == null || !cardNumber.matches("\\d{12,19}")) {
            throw new BadRequestException("details.cardNumber must be 12 to 19 digits");
        }
    }

    @Override
    public GatewayResponse pay(Map<String, String> details, BigDecimal amount) {
        return paymentGateway.charge(getPaymentMethod(), details.get("cardNumber"), amount);
    }
}
