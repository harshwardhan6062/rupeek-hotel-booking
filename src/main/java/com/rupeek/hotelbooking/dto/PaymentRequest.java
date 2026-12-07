package com.rupeek.hotelbooking.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * method is the strategy name (CARD, UPI, WALLET). details carries the method specific fields,
 * e.g. cardNumber for CARD, vpa for UPI, walletId for WALLET. Each strategy validates its own details,
 * so a new payment method needs no change here.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    @NotBlank
    private String method;
    @Builder.Default
    private Map<String, String> details = new HashMap<>();
}
