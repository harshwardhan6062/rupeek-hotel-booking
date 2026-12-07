package com.rupeek.hotelbooking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentTest {

    private Payment newPayment() {
        return Payment.builder().id("p-1").bookingId("b-1").method("CARD").amount(new BigDecimal("1000")).build();
    }

    @Test
    void shouldTrackPartialAndFullRefunds() {
        Payment payment = newPayment();
        payment.markSuccess("txn-1");

        payment.recordRefund(new BigDecimal("400"));
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, payment.getStatus());
        payment.recordRefund(new BigDecimal("600"));
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void shouldRejectInvalidPaymentTransitions() {
        Payment failed = newPayment();
        failed.markFailed();
        assertThrows(IllegalStateException.class, () -> failed.markSuccess("txn-1"));
        assertThrows(IllegalStateException.class, () -> failed.recordRefund(BigDecimal.ONE));

        Payment paid = newPayment();
        paid.markSuccess("txn-2");
        assertThrows(IllegalStateException.class, () -> paid.recordRefund(new BigDecimal("1001")));
    }
}
