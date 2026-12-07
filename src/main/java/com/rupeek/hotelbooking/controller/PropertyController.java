package com.rupeek.hotelbooking.controller;

import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.dto.SearchResult;
import com.rupeek.hotelbooking.model.Amenity;
import com.rupeek.hotelbooking.service.SearchService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final SearchService searchService;

    @GetMapping("/search")
    public ResponseEntity<List<SearchResult>> search(@RequestParam String city,
                                                     @RequestParam LocalDate checkIn,
                                                     @RequestParam LocalDate checkOut,
                                                     @RequestParam int guests,
                                                     @RequestParam(required = false) String locality,
                                                     @RequestParam(required = false) BigDecimal minPrice,
                                                     @RequestParam(required = false) BigDecimal maxPrice,
                                                     @RequestParam(required = false) Set<Amenity> amenities,
                                                     @RequestParam(required = false) Integer minStars) {
        SearchCriteria criteria = SearchCriteria.builder()
                .city(city)
                .locality(locality)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .guests(guests)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .amenities(amenities)
                .minStars(minStars)
                .build();
        return ResponseEntity.ok(searchService.search(criteria));
    }
}
