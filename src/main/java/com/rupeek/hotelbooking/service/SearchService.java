package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.RoomAvailability;
import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.dto.SearchResult;
import com.rupeek.hotelbooking.exception.BadRequestException;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import com.rupeek.hotelbooking.repository.PropertyRepository;
import com.rupeek.hotelbooking.strategy.search.SearchFilter;
import com.rupeek.hotelbooking.util.DateUtils;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final PropertyRepository propertyRepository;
    private final InventoryService inventoryService;
    private final List<SearchFilter> searchFilters;
    private final Clock clock;

    public List<SearchResult> search(SearchCriteria criteria) {
        validate(criteria);
        long nights = DateUtils.nights(criteria.getCheckIn(), criteria.getCheckOut());

        List<SearchResult> results = new ArrayList<>();
        for (Property property : propertyRepository.findByCity(criteria.getCity())) {
            List<RoomAvailability> availableRooms = new ArrayList<>();
            for (RoomType roomType : property.getRoomTypes()) {
                if (!matchesFilters(property, roomType, criteria)) {
                    continue;
                }
                int available = inventoryService.getAvailableRooms(roomType, criteria.getCheckIn(), criteria.getCheckOut());
                if (available > 0) {
                    availableRooms.add(RoomAvailability.builder()
                            .roomTypeId(roomType.getId())
                            .name(roomType.getName())
                            .maxGuests(roomType.getMaxGuests())
                            .availableRooms(available)
                            .pricePerNight(roomType.getPricePerNight())
                            .totalPrice(roomType.calculatePrice(nights))
                            .build());
                }
            }
            if (!availableRooms.isEmpty()) {
                results.add(SearchResult.builder()
                        .propertyId(property.getId())
                        .name(property.getName())
                        .city(property.getCity())
                        .locality(property.getLocality())
                        .starRating(property.getStarRating())
                        .amenities(property.getAmenities())
                        .availableRooms(availableRooms)
                        .build());
            }
        }
        return results;
    }

    private boolean matchesFilters(Property property, RoomType roomType, SearchCriteria criteria) {
        return searchFilters.stream().allMatch(filter -> filter.matches(property, roomType, criteria));
    }

    private void validate(SearchCriteria criteria) {
        if (criteria.getCity() == null || criteria.getCity().isBlank()) {
            throw new BadRequestException("city is required");
        }
        if (criteria.getGuests() < 1) {
            throw new BadRequestException("guests must be at least 1");
        }
        DateUtils.validateStay(criteria.getCheckIn(), criteria.getCheckOut());
        if (criteria.getMinPrice() != null && criteria.getMaxPrice() != null
                && criteria.getMinPrice().compareTo(criteria.getMaxPrice()) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice");
        }
        if (criteria.getCheckIn().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("checkIn cannot be in the past");
        }
    }
}
