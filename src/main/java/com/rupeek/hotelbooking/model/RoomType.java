package com.rupeek.hotelbooking.model;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RoomType {
    private final String id;
    private final String name;
    private final int maxGuests;
    private final int totalRooms;
    private final BigDecimal pricePerNight;

    public BigDecimal calculatePrice(long nights) {
        return pricePerNight.multiply(BigDecimal.valueOf(nights));
    }
}
