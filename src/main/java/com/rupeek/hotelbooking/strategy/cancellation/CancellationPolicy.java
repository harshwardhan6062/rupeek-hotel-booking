package com.rupeek.hotelbooking.strategy.cancellation;

import com.rupeek.hotelbooking.model.Booking;
import java.math.BigDecimal;

public interface CancellationPolicy {
    boolean isCancellable(Booking booking);

    BigDecimal calculateRefund(Booking booking);
}
