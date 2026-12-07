package com.rupeek.hotelbooking.repository.impl;

import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.BookingStatus;
import com.rupeek.hotelbooking.repository.BookingRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryBookingRepository implements BookingRepository {

    private final Map<String, Booking> store = new ConcurrentHashMap<>();

    @Override
    public Booking save(Booking entity) {
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<Booking> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Booking> findByStatus(BookingStatus status) {
        return store.values().stream().filter(booking -> booking.getStatus() == status).toList();
    }
}
