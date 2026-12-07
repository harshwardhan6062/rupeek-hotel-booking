package com.rupeek.hotelbooking.gateway;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class GatewayResponse {
    private boolean success;
    private String transactionId;
    private String message;
}
