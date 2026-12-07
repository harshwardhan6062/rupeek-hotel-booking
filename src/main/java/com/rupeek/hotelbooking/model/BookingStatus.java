package com.rupeek.hotelbooking.model;

public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PAYMENT_FAILED,
    EXPIRED,
    CANCELLED;

    public boolean canTransitionTo(BookingStatus next) {
        switch (this) {
            case PENDING_PAYMENT:
                return next == CONFIRMED || next == PAYMENT_FAILED || next == EXPIRED || next == CANCELLED;
            case CONFIRMED:
                return next == CANCELLED;
            default:
                return false;
        }
    }
}
