package com.rupeek.hotelbooking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rupeek.hotelbooking.exception.InvalidBookingStateException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BookingTest {

    @Test
    void shouldAllowOnlyValidTransitions() {
        assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.CONFIRMED));
        assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.EXPIRED));
        assertTrue(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CANCELLED));
        assertFalse(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.PENDING_PAYMENT));
        assertFalse(BookingStatus.CANCELLED.canTransitionTo(BookingStatus.CONFIRMED));
        assertFalse(BookingStatus.EXPIRED.canTransitionTo(BookingStatus.CONFIRMED));
        assertFalse(BookingStatus.PAYMENT_FAILED.canTransitionTo(BookingStatus.CANCELLED));
    }

    @Test
    void shouldRejectIllegalTransitionOnBooking() {
        Booking booking = Booking.builder().id("b-1").totalAmount(BigDecimal.TEN).build();
        booking.confirm("p-1");

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertThrows(InvalidBookingStateException.class, booking::expire);
        assertThrows(InvalidBookingStateException.class, () -> booking.confirm("p-2"));
    }
}
