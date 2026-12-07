package com.rupeek.hotelbooking.repository.impl;

import com.rupeek.hotelbooking.model.Owner;
import com.rupeek.hotelbooking.repository.OwnerRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryOwnerRepository implements OwnerRepository {

    private final Map<String, Owner> store = new ConcurrentHashMap<>();

    @Override
    public Owner save(Owner entity) {
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<Owner> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }
}
