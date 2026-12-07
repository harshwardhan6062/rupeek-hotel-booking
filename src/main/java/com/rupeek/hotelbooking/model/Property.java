package com.rupeek.hotelbooking.model;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Property {
    private final String id;
    private final String ownerId;
    private final String name;
    private final String city;
    private final String locality;
    private final int starRating;
    private final Set<Amenity> amenities;
    private final List<RoomType> roomTypes;

    public Optional<RoomType> findRoomType(String roomTypeId) {
        return roomTypes.stream().filter(roomType -> roomType.getId().equals(roomTypeId)).findFirst();
    }
}
