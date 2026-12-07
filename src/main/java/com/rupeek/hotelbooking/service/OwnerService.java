package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.CreateOwnerRequest;
import com.rupeek.hotelbooking.dto.OwnerResponse;
import com.rupeek.hotelbooking.dto.PropertyRequest;
import com.rupeek.hotelbooking.exception.ResourceNotFoundException;
import com.rupeek.hotelbooking.model.Owner;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import com.rupeek.hotelbooking.repository.OwnerRepository;
import com.rupeek.hotelbooking.repository.PropertyRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OwnerService {

    private final OwnerRepository ownerRepository;
    private final PropertyRepository propertyRepository;

    public OwnerResponse createOwner(CreateOwnerRequest request) {
        Owner owner = Owner.builder()
                .id(UUID.randomUUID().toString())
                .name(request.getName())
                .build();
        ownerRepository.save(owner);
        request.getProperties().forEach(propertyRequest -> addPropertyToOwner(owner, propertyRequest));
        log.info("Onboarded owner {} with {} properties", owner.getId(), owner.getPropertyIds().size());
        return toResponse(owner);
    }

    public Property addProperty(String ownerId, PropertyRequest request) {
        return addPropertyToOwner(findOwner(ownerId), request);
    }

    public OwnerResponse getOwner(String ownerId) {
        return toResponse(findOwner(ownerId));
    }

    private Property addPropertyToOwner(Owner owner, PropertyRequest request) {
        List<RoomType> roomTypes = request.getRoomTypes().stream()
                .map(roomType -> RoomType.builder()
                        .id(UUID.randomUUID().toString())
                        .name(roomType.getName())
                        .maxGuests(roomType.getMaxGuests())
                        .totalRooms(roomType.getTotalRooms())
                        .pricePerNight(roomType.getPricePerNight())
                        .build())
                .toList();

        Property property = Property.builder()
                .id(UUID.randomUUID().toString())
                .ownerId(owner.getId())
                .name(request.getName())
                .city(request.getCity())
                .locality(request.getLocality())
                .starRating(request.getStarRating())
                .amenities(request.getAmenities() == null ? Set.of() : Set.copyOf(request.getAmenities()))
                .roomTypes(roomTypes)
                .build();

        propertyRepository.save(property);
        owner.addProperty(property.getId());
        ownerRepository.save(owner);
        return property;
    }

    private Owner findOwner(String ownerId) {
        return ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found: " + ownerId));
    }

    private OwnerResponse toResponse(Owner owner) {
        List<Property> properties = owner.getPropertyIds().stream()
                .map(propertyRepository::findById)
                .flatMap(Optional::stream)
                .toList();
        return new OwnerResponse(owner.getId(), owner.getName(), properties);
    }
}
