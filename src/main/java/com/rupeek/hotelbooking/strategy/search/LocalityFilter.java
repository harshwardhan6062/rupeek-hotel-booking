package com.rupeek.hotelbooking.strategy.search;

import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import org.springframework.stereotype.Component;

@Component
public class LocalityFilter implements SearchFilter {

    @Override
    public boolean matches(Property property, RoomType roomType, SearchCriteria criteria) {
        if (criteria.getLocality() == null || criteria.getLocality().isBlank()) {
            return true;
        }
        return property.getLocality().equalsIgnoreCase(criteria.getLocality().trim());
    }
}
