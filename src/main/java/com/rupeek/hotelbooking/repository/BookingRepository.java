package com.rupeek.hotelbooking.repository;

import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.BookingStatus;
import java.util.List;
import java.util.Optional;

public interface BookingRepository {
    Booking save(Booking booking);

    Optional<Booking> findById(String id);

    List<Booking> findByStatus(BookingStatus status);
}
