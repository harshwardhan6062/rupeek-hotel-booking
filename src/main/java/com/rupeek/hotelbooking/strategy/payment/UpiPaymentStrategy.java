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
public class UpiPaymentStrategy implements PaymentStrategy {

    private final PaymentGateway paymentGateway;

    @Override
    public String getPaymentMethod() {
        return "UPI";
    }

    @Override
    public void validate(Map<String, String> details) {
        String vpa = details.get("vpa");
        if (vpa == null || !vpa.matches("[\\w.\\-]+@\\w+")) {
            throw new BadRequestException("details.vpa must look like name@bank");
        }
    }

    @Override
    public GatewayResponse pay(Map<String, String> details, BigDecimal amount) {
        return paymentGateway.charge(getPaymentMethod(), details.get("vpa"), amount);
    }
}
