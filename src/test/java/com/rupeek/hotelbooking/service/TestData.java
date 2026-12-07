package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.CreateOwnerRequest;
import com.rupeek.hotelbooking.dto.PropertyRequest;
import com.rupeek.hotelbooking.dto.RoomTypeRequest;
import com.rupeek.hotelbooking.model.Amenity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

final class TestData {

    private TestData() {
    }

    static PropertyRequest property(String name, String city, String locality, int stars, Set<Amenity> amenities,
                                    int rooms, long price) {
        return PropertyRequest.builder()
                .name(name)
                .city(city)
                .locality(locality)
                .starRating(stars)
                .amenities(amenities)
                .roomTypes(List.of(RoomTypeRequest.builder()
                        .name("Deluxe")
                        .maxGuests(2)
                        .totalRooms(rooms)
                        .pricePerNight(BigDecimal.valueOf(price))
                        .build()))
                .build();
    }

    static CreateOwnerRequest owner(String name, PropertyRequest... properties) {
        return CreateOwnerRequest.builder().name(name).properties(List.of(properties)).build();
    }
}
