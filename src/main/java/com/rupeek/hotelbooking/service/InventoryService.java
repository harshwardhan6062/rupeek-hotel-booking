package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.exception.RoomNotAvailableException;
import com.rupeek.hotelbooking.model.RoomType;
import com.rupeek.hotelbooking.repository.InventoryRepository;
import com.rupeek.hotelbooking.util.LockManager;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final LockManager lockManager;

    public int getAvailableRooms(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        int maxBooked = 0;
        for (LocalDate date = checkIn; date.isBefore(checkOut); date = date.plusDays(1)) {
            maxBooked = Math.max(maxBooked, inventoryRepository.getBookedRooms(roomType.getId(), date));
        }
        return roomType.getTotalRooms() - maxBooked;
    }

    /**
     * Check and reserve happen under one lock per room type, so two requests can't both take the last room.
     */
    public void reserveRoom(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        lockManager.withLock(lockKey(roomType.getId()), () -> {
            if (getAvailableRooms(roomType, checkIn, checkOut) <= 0) {
                throw new RoomNotAvailableException("No " + roomType.getName() + " rooms available from "
                        + checkIn + " to " + checkOut);
            }
            updateInventory(roomType.getId(), checkIn, checkOut, 1);
        });
    }

    public void releaseRoom(String roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        lockManager.withLock(lockKey(roomTypeId), () -> updateInventory(roomTypeId, checkIn, checkOut, -1));
    }

    private void updateInventory(String roomTypeId, LocalDate checkIn, LocalDate checkOut, int delta) {
        for (LocalDate date = checkIn; date.isBefore(checkOut); date = date.plusDays(1)) {
            inventoryRepository.updateBookedRooms(roomTypeId, date, delta);
        }
    }

    private String lockKey(String roomTypeId) {
        return "inventory:" + roomTypeId;
    }
}
