package com.rupeek.hotelbooking.dto;

import com.rupeek.hotelbooking.model.Amenity;
import java.util.List;
import java.util.Set;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SearchResult {
    private String propertyId;
    private String name;
    private String city;
    private String locality;
    private int starRating;
    private Set<Amenity> amenities;
    private List<RoomAvailability> availableRooms;
}
