package com.rupeek.hotelbooking.strategy.search;

import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import org.springframework.stereotype.Component;

@Component
public class PriceFilter implements SearchFilter {

    @Override
    public boolean matches(Property property, RoomType roomType, SearchCriteria criteria) {
        if (criteria.getMinPrice() != null && roomType.getPricePerNight().compareTo(criteria.getMinPrice()) < 0) {
            return false;
        }
        return criteria.getMaxPrice() == null || roomType.getPricePerNight().compareTo(criteria.getMaxPrice()) <= 0;
    }
}
