package com.rupeek.hotelbooking.repository.impl;

import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.repository.PropertyRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryPropertyRepository implements PropertyRepository {

    private final Map<String, Property> store = new ConcurrentHashMap<>();

    @Override
    public Property save(Property entity) {
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<Property> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Property> findByCity(String city) {
        return store.values().stream()
                .filter(property -> property.getCity().trim().equalsIgnoreCase(city.trim()))
                .toList();
    }
}
