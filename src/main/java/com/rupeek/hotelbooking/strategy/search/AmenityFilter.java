package com.rupeek.hotelbooking.strategy.search;

import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import org.springframework.stereotype.Component;

@Component
public class AmenityFilter implements SearchFilter {

    @Override
    public boolean matches(Property property, RoomType roomType, SearchCriteria criteria) {
        if (criteria.getAmenities() == null || criteria.getAmenities().isEmpty()) {
            return true;
        }
        return property.getAmenities().containsAll(criteria.getAmenities());
    }
}
