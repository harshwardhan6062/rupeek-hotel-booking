package com.rupeek.hotelbooking.dto;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RoomAvailability {
    private String roomTypeId;
    private String name;
    private int maxGuests;
    private int availableRooms;
    private BigDecimal pricePerNight;
    private BigDecimal totalPrice;
}
