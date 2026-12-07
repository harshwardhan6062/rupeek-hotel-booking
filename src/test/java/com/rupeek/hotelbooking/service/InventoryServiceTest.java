package com.rupeek.hotelbooking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.rupeek.hotelbooking.exception.RoomNotAvailableException;
import com.rupeek.hotelbooking.model.RoomType;
import com.rupeek.hotelbooking.repository.impl.InMemoryInventoryRepository;
import com.rupeek.hotelbooking.util.LockManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventoryServiceTest {

    private InventoryService inventoryService;
    private RoomType roomType;
    private final LocalDate day = LocalDate.now().plusDays(10);

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(new InMemoryInventoryRepository(), new LockManager());
        roomType = RoomType.builder().id("rt-1").name("Deluxe").maxGuests(2).totalRooms(1)
                .pricePerNight(BigDecimal.valueOf(5000)).build();
    }

    @Test
    void shouldNotAllowOverlappingBookingsWhenSoldOut() {
        inventoryService.reserveRoom(roomType, day, day.plusDays(2));

        assertThrows(RoomNotAvailableException.class,
                () -> inventoryService.reserveRoom(roomType, day.plusDays(1), day.plusDays(3)));
    }

    @Test
    void shouldAllowBackToBackBookings() {
        inventoryService.reserveRoom(roomType, day, day.plusDays(2));
        inventoryService.reserveRoom(roomType, day.plusDays(2), day.plusDays(4));

        assertEquals(0, inventoryService.getAvailableRooms(roomType, day, day.plusDays(4)));
    }

    @Test
    void shouldMakeRoomAvailableAfterRelease() {
        inventoryService.reserveRoom(roomType, day, day.plusDays(2));
        inventoryService.releaseRoom(roomType.getId(), day, day.plusDays(2));

        assertEquals(1, inventoryService.getAvailableRooms(roomType, day, day.plusDays(2)));
    }

    @Test
    void shouldNotOverbookUnderConcurrentRequests() throws InterruptedException {
        int threads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    startSignal.await();
                    inventoryService.reserveRoom(roomType, day, day.plusDays(2));
                    successCount.incrementAndGet();
                } catch (RoomNotAvailableException | InterruptedException ignored) {
                    // expected for all but one thread
                }
            });
        }
        startSignal.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        assertEquals(1, successCount.get());
    }
}
