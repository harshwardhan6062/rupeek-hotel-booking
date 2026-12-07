package com.rupeek.hotelbooking.repository;

import com.rupeek.hotelbooking.model.Payment;
import java.util.Optional;

public interface PaymentRepository {
    Payment save(Payment payment);

    Optional<Payment> findById(String id);
}
