package com.rupeek.hotelbooking.repository.impl;

import com.rupeek.hotelbooking.repository.InventoryRepository;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryInventoryRepository implements InventoryRepository {

    // key: roomTypeId|date -> number of rooms booked that night
    private final Map<String, Integer> bookedRooms = new ConcurrentHashMap<>();

    @Override
    public int getBookedRooms(String roomTypeId, LocalDate date) {
        return bookedRooms.getOrDefault(key(roomTypeId, date), 0);
    }

    @Override
    public void updateBookedRooms(String roomTypeId, LocalDate date, int delta) {
        bookedRooms.merge(key(roomTypeId, date), delta, Integer::sum);
    }

    private String key(String roomTypeId, LocalDate date) {
        return roomTypeId + "|" + date;
    }
}
