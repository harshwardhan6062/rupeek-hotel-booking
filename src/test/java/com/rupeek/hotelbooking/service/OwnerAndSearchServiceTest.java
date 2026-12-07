package com.rupeek.hotelbooking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rupeek.hotelbooking.dto.OwnerResponse;
import com.rupeek.hotelbooking.dto.SearchCriteria;
import com.rupeek.hotelbooking.dto.SearchResult;
import com.rupeek.hotelbooking.exception.BadRequestException;
import com.rupeek.hotelbooking.exception.ResourceNotFoundException;
import com.rupeek.hotelbooking.model.Amenity;
import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.Property;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OwnerAndSearchServiceTest {

    private static final String CITY = ServiceTestFixture.CITY;
    private static final LocalDate CHECK_IN = ServiceTestFixture.TODAY.plusDays(10);
    private static final LocalDate CHECK_OUT = CHECK_IN.plusDays(2);

    private final ServiceTestFixture fixture = new ServiceTestFixture();
    private final OwnerService ownerService = fixture.ownerService;
    private final SearchService searchService = fixture.searchService;

    private OwnerResponse onboardChain() {
        return ownerService.createOwner(TestData.owner("Chain",
                TestData.property("Budget Inn", CITY, "Whitefield", 2, Set.of(Amenity.WIFI), 3, 2000),
                TestData.property("Grand Palace", CITY, "Indiranagar", 5, Set.of(Amenity.WIFI, Amenity.POOL), 3, 9000)));
    }

    private SearchCriteria.SearchCriteriaBuilder criteria() {
        return SearchCriteria.builder().city(CITY).checkIn(CHECK_IN).checkOut(CHECK_OUT).guests(2);
    }

    private List<String> names(SearchCriteria criteria) {
        return searchService.search(criteria).stream().map(SearchResult::getName).sorted().toList();
    }

    @Test
    void shouldOnboardStandaloneAndChainOwnersTheSameWay() {
        OwnerResponse chain = onboardChain();
        OwnerResponse standalone = ownerService.createOwner(TestData.owner("Solo",
                TestData.property("Lake View", CITY, "HSR", 4, Set.of(), 2, 4000)));
        Property added = ownerService.addProperty(chain.getId(),
                TestData.property("Third", CITY, "Koramangala", 3, Set.of(), 2, 2500));

        assertEquals(1, standalone.getProperties().size());
        assertEquals(3, ownerService.getOwner(chain.getId()).getProperties().size());
        assertEquals(chain.getId(), added.getOwnerId());
        assertThrows(ResourceNotFoundException.class, () -> ownerService.getOwner("unknown"));
    }

    @Test
    void shouldApplySearchFilters() {
        onboardChain();

        assertEquals(List.of("Budget Inn", "Grand Palace"), names(criteria().build()));
        assertEquals(List.of("Budget Inn", "Grand Palace"), names(criteria().city(" bengaluru ").build()));
        assertEquals(List.of("Grand Palace"), names(criteria().locality("indiranagar").build()));
        assertEquals(List.of("Budget Inn"), names(criteria().maxPrice(BigDecimal.valueOf(5000)).build()));
        assertEquals(List.of("Grand Palace"), names(criteria().minPrice(BigDecimal.valueOf(5000)).build()));
        assertEquals(List.of("Grand Palace"), names(criteria().amenities(Set.of(Amenity.POOL)).build()));
        assertEquals(List.of("Grand Palace"), names(criteria().minStars(4).build()));
        assertTrue(names(criteria().guests(3).build()).isEmpty());
        assertTrue(names(criteria().city("Mumbai").build()).isEmpty());
    }

    @Test
    void shouldReturnAvailableRoomCountAndTotalPrice() {
        Property hotel = fixture.onboardHotel(3);
        fixture.book(hotel, 10, 2);
        fixture.book(hotel, 11, 2);

        SearchResult overlapping = searchService.search(criteria().build()).get(0);
        SearchResult later = searchService.search(criteria()
                .checkIn(CHECK_IN.plusDays(5)).checkOut(CHECK_IN.plusDays(6)).build()).get(0);

        assertEquals(1, overlapping.getAvailableRooms().get(0).getAvailableRooms());
        assertEquals(0, BigDecimal.valueOf(10000).compareTo(overlapping.getAvailableRooms().get(0).getTotalPrice()));
        assertEquals(3, later.getAvailableRooms().get(0).getAvailableRooms());
    }

    @Test
    void shouldHideSoldOutPropertyUntilBookingIsCancelled() {
        Property hotel = fixture.onboardHotel(1);
        Booking booking = fixture.book(hotel, 10, 2);
        assertTrue(searchService.search(criteria().build()).isEmpty());

        fixture.bookingService.cancelBooking(booking.getId());
        assertEquals(List.of("Lake View"), names(criteria().build()));
    }

    @Test
    void shouldRejectInvalidSearch() {
        assertThrows(BadRequestException.class, () -> searchService.search(criteria()
                .checkIn(ServiceTestFixture.TODAY.minusDays(1)).build()));
        assertThrows(BadRequestException.class, () -> searchService.search(criteria()
                .checkIn(CHECK_OUT).checkOut(CHECK_IN).build()));
        assertThrows(BadRequestException.class, () -> searchService.search(criteria().city(null).build()));
        assertThrows(BadRequestException.class, () -> searchService.search(criteria()
                .minPrice(BigDecimal.valueOf(5000)).maxPrice(BigDecimal.valueOf(1000)).build()));
    }
}
