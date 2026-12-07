package com.rupeek.hotelbooking.repository;

import java.time.LocalDate;

/**
 * Tracks how many rooms of a room type are booked on a given night.
 */
public interface InventoryRepository {
    int getBookedRooms(String roomTypeId, LocalDate date);

    void updateBookedRooms(String roomTypeId, LocalDate date, int delta);
}
