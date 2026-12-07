package com.rupeek.hotelbooking.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.strategy.cancellation.DefaultCancellationPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DefaultCancellationPolicyTest {

    private static final LocalDate CHECK_IN = LocalDate.of(2026, 12, 20);

    private final Booking booking = Booking.builder()
            .id("b-1")
            .checkIn(CHECK_IN)
            .checkOut(CHECK_IN.plusDays(2))
            .totalAmount(new BigDecimal("10000.00"))
            .build();

    private DefaultCancellationPolicy policyAt(LocalDateTime now) {
        return new DefaultCancellationPolicy(Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private BigDecimal refundAt(LocalDateTime now) {
        return policyAt(now).calculateRefund(booking);
    }

    @Test
    void shouldGiveFullRefundWithExactly48HoursNotice() {
        assertEquals(new BigDecimal("10000.00"), refundAt(CHECK_IN.minusDays(2).atStartOfDay()));
    }

    @Test
    void shouldGiveHalfRefundJustUnder48Hours() {
        assertEquals(new BigDecimal("5000.00"), refundAt(CHECK_IN.minusDays(2).atStartOfDay().plusMinutes(1)));
    }

    @Test
    void shouldAllowCancellationOnlyBeforeCheckInDay() {
        assertTrue(policyAt(CHECK_IN.minusDays(1).atTime(23, 59)).isCancellable(booking));
        assertFalse(policyAt(CHECK_IN.atStartOfDay()).isCancellable(booking));
    }
}
