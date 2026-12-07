package com.rupeek.hotelbooking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/**
 * Saved as INITIATED before calling the gateway, so a crash mid-call leaves a record that can be reconciled.
 * INITIATED -> SUCCESS | FAILED, SUCCESS -> PARTIALLY_REFUNDED | REFUNDED.
 */
@Getter
public class Payment {
    private final String id;
    private final String bookingId;
    private final String method;
    private final BigDecimal amount;
    private final LocalDateTime createdAt;
    private volatile PaymentStatus status = PaymentStatus.INITIATED;
    private volatile String transactionId;
    private volatile BigDecimal refundedAmount = BigDecimal.ZERO;

    @Builder
    private Payment(String id, String bookingId, String method, BigDecimal amount, LocalDateTime createdAt) {
        this.id = id;
        this.bookingId = bookingId;
        this.method = method;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public void markSuccess(String transactionId) {
        requireStatus(PaymentStatus.INITIATED);
        this.transactionId = transactionId;
        this.status = PaymentStatus.SUCCESS;
    }

    public void markFailed() {
        requireStatus(PaymentStatus.INITIATED);
        this.status = PaymentStatus.FAILED;
    }

    public void recordRefund(BigDecimal refund) {
        if (status != PaymentStatus.SUCCESS && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalStateException("Payment " + id + " in status " + status + " cannot be refunded");
        }
        BigDecimal totalRefunded = refundedAmount.add(refund);
        if (totalRefunded.compareTo(amount) > 0) {
            throw new IllegalStateException("Refund exceeds the amount paid for payment " + id);
        }
        this.refundedAmount = totalRefunded;
        this.status = totalRefunded.compareTo(amount) == 0 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
    }

    private void requireStatus(PaymentStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Payment " + id + " is " + status + ", expected " + expected);
        }
    }
}
