package com.rupeek.hotelbooking.model;

import com.rupeek.hotelbooking.exception.InvalidBookingStateException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/**
 * Every booking starts as PENDING_PAYMENT. Status only changes through the methods below,
 * which enforce the allowed transitions in {@link BookingStatus}.
 */
@Getter
public class Booking {
    private final String id;
    private final String guestName;
    private final String propertyId;
    private final String roomTypeId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int guests;
    private final BigDecimal totalAmount;
    private final LocalDateTime createdAt;
    private volatile BookingStatus status = BookingStatus.PENDING_PAYMENT;
    private volatile String paymentId;
    private volatile BigDecimal refundAmount = BigDecimal.ZERO;

    @Builder
    private Booking(String id, String guestName, String propertyId, String roomTypeId, LocalDate checkIn,
                    LocalDate checkOut, int guests, BigDecimal totalAmount, LocalDateTime createdAt) {
        this.id = id;
        this.guestName = guestName;
        this.propertyId = propertyId;
        this.roomTypeId = roomTypeId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
    }

    public void confirm(String paymentId) {
        validateTransition(BookingStatus.CONFIRMED);
        this.paymentId = paymentId;
        this.status = BookingStatus.CONFIRMED;
    }

    public void markPaymentFailed() {
        moveTo(BookingStatus.PAYMENT_FAILED);
    }

    public void expire() {
        moveTo(BookingStatus.EXPIRED);
    }

    public void cancel(BigDecimal refundAmount) {
        validateTransition(BookingStatus.CANCELLED);
        this.refundAmount = refundAmount;
        this.status = BookingStatus.CANCELLED;
    }

    public void validateTransition(BookingStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidBookingStateException("Booking " + id + " cannot move from " + status + " to " + next);
        }
    }

    private void moveTo(BookingStatus next) {
        validateTransition(next);
        this.status = next;
    }
}
