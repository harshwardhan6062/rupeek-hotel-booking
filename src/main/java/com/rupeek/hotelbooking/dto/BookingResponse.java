package com.rupeek.hotelbooking.dto;

import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BookingResponse {
    private String id;
    private String guestName;
    private String propertyId;
    private String roomTypeId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guests;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private BigDecimal refundAmount;
    private LocalDateTime createdAt;

    public static BookingResponse from(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .guestName(booking.getGuestName())
                .propertyId(booking.getPropertyId())
                .roomTypeId(booking.getRoomTypeId())
                .checkIn(booking.getCheckIn())
                .checkOut(booking.getCheckOut())
                .guests(booking.getGuests())
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus())
                .refundAmount(booking.getRefundAmount())
                .createdAt(booking.getCreatedAt())
                .build();
    }
}
