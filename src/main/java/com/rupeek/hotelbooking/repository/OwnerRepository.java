package com.rupeek.hotelbooking.repository;

import com.rupeek.hotelbooking.model.Owner;
import java.util.Optional;

public interface OwnerRepository {
    Owner save(Owner owner);

    Optional<Owner> findById(String id);
}
