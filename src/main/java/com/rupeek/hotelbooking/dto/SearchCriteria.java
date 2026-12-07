package com.rupeek.hotelbooking.dto;

import com.rupeek.hotelbooking.model.Amenity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SearchCriteria {
    private String city;
    private String locality;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guests;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Set<Amenity> amenities;
    private Integer minStars;
}
