package com.rupeek.hotelbooking.repository.impl;

import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.repository.PaymentRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<String, Payment> store = new ConcurrentHashMap<>();

    @Override
    public Payment save(Payment entity) {
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<Payment> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }
}
