package com.rupeek.hotelbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomTypeRequest {
    @NotBlank
    private String name;
    @Min(1)
    private int maxGuests;
    @Min(1)
    private int totalRooms;
    @NotNull
    @Positive
    private BigDecimal pricePerNight;
}
