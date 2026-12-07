package com.rupeek.hotelbooking.controller;

import com.rupeek.hotelbooking.dto.CreateOwnerRequest;
import com.rupeek.hotelbooking.dto.OwnerResponse;
import com.rupeek.hotelbooking.dto.PropertyRequest;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.service.OwnerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owners")
@RequiredArgsConstructor
public class OwnerController {

    private final OwnerService ownerService;

    @PostMapping
    public ResponseEntity<OwnerResponse> createOwner(@Valid @RequestBody CreateOwnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ownerService.createOwner(request));
    }

    @PostMapping("/{ownerId}/properties")
    public ResponseEntity<Property> addProperty(@PathVariable String ownerId,
                                                @Valid @RequestBody PropertyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ownerService.addProperty(ownerId, request));
    }

    @GetMapping("/{ownerId}")
    public ResponseEntity<OwnerResponse> getOwner(@PathVariable String ownerId) {
        return ResponseEntity.ok(ownerService.getOwner(ownerId));
    }
}
