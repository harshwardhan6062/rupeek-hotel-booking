package com.rupeek.hotelbooking.repository;

import com.rupeek.hotelbooking.model.Property;
import java.util.List;
import java.util.Optional;

public interface PropertyRepository {
    Property save(Property property);

    Optional<Property> findById(String id);

    List<Property> findByCity(String city);
}
