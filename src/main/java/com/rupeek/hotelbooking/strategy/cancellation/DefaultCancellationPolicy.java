package com.rupeek.hotelbooking.strategy.cancellation;

import com.rupeek.hotelbooking.model.Booking;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Cancellable until the day before check-in. Full refund with at least 48 hours notice
 * (measured to the start of the check-in day), otherwise 50%.
 */
@Component
@RequiredArgsConstructor
public class DefaultCancellationPolicy implements CancellationPolicy {

    private static final Duration FULL_REFUND_NOTICE = Duration.ofHours(48);

    private final Clock clock;

    @Override
    public boolean isCancellable(Booking booking) {
        return LocalDate.now(clock).isBefore(booking.getCheckIn());
    }

    @Override
    public BigDecimal calculateRefund(Booking booking) {
        Duration notice = Duration.between(LocalDateTime.now(clock), booking.getCheckIn().atStartOfDay());
        if (notice.compareTo(FULL_REFUND_NOTICE) >= 0) {
            return booking.getTotalAmount();
        }
        return booking.getTotalAmount().divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }
}
