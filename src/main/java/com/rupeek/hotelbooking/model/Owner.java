package com.rupeek.hotelbooking.model;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Builder;
import lombok.Getter;

/**
 * An owner can have one or many properties. A standalone hotel is just an owner with a single property.
 */
@Getter
@Builder
public class Owner {
    private final String id;
    private final String name;
    @Builder.Default
    private final List<String> propertyIds = new CopyOnWriteArrayList<>();

    public void addProperty(String propertyId) {
        propertyIds.add(propertyId);
    }
}
