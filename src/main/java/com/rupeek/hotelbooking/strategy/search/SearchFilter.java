package com.rupeek.hotelbooking.strategy.search;

import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;

/**
 * Add a new search filter by implementing this interface and registering it as a Spring bean.
 */
public interface SearchFilter {
    boolean matches(Property property, RoomType roomType, SearchCriteria criteria);
}
