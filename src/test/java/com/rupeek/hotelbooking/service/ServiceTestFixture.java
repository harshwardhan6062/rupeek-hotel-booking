package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.BookingRequest;
import com.rupeek.hotelbooking.dto.PaymentRequest;
import com.rupeek.hotelbooking.gateway.GatewayResponse;
import com.rupeek.hotelbooking.gateway.PaymentGateway;
import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.repository.impl.InMemoryBookingRepository;
import com.rupeek.hotelbooking.repository.impl.InMemoryInventoryRepository;
import com.rupeek.hotelbooking.repository.impl.InMemoryOwnerRepository;
import com.rupeek.hotelbooking.repository.impl.InMemoryPaymentRepository;
import com.rupeek.hotelbooking.repository.impl.InMemoryPropertyRepository;
import com.rupeek.hotelbooking.strategy.cancellation.DefaultCancellationPolicy;
import com.rupeek.hotelbooking.strategy.payment.CardPaymentStrategy;
import com.rupeek.hotelbooking.strategy.payment.PaymentStrategyFactory;
import com.rupeek.hotelbooking.strategy.payment.UpiPaymentStrategy;
import com.rupeek.hotelbooking.strategy.payment.WalletPaymentStrategy;
import com.rupeek.hotelbooking.strategy.search.AmenityFilter;
import com.rupeek.hotelbooking.strategy.search.GuestCapacityFilter;
import com.rupeek.hotelbooking.strategy.search.LocalityFilter;
import com.rupeek.hotelbooking.strategy.search.PriceFilter;
import com.rupeek.hotelbooking.strategy.search.StarRatingFilter;
import com.rupeek.hotelbooking.util.LockManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Wires the real services with in-memory repositories, a controllable clock and a fake gateway.
 */
class ServiceTestFixture {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    static final String CITY = "Bengaluru";

    final MutableClock clock = new MutableClock(TODAY.atTime(10, 0).toInstant(ZoneOffset.UTC));
    final FakePaymentGateway gateway = new FakePaymentGateway();
    final LockManager lockManager = new LockManager();
    final InMemoryPropertyRepository propertyRepository = new InMemoryPropertyRepository();
    final InMemoryPaymentRepository paymentRepository = new InMemoryPaymentRepository();
    final InventoryService inventoryService = new InventoryService(new InMemoryInventoryRepository(), lockManager);
    final OwnerService ownerService = new OwnerService(new InMemoryOwnerRepository(), propertyRepository);
    final SearchService searchService = new SearchService(propertyRepository, inventoryService,
            List.of(new LocalityFilter(), new AmenityFilter(), new StarRatingFilter(), new PriceFilter(),
                    new GuestCapacityFilter()), clock);
    final PaymentService paymentService = new PaymentService(paymentRepository, new PaymentStrategyFactory(List.of(
            new CardPaymentStrategy(gateway), new UpiPaymentStrategy(gateway), new WalletPaymentStrategy(gateway))),
            gateway, clock);
    final BookingService bookingService = new BookingService(new InMemoryBookingRepository(), propertyRepository,
            inventoryService, paymentService, new DefaultCancellationPolicy(clock), lockManager, clock, 15);

    Property onboardHotel(int rooms) {
        return ownerService.createOwner(TestData.owner("Owner",
                TestData.property("Lake View", CITY, "HSR", 4, Set.of(), rooms, 5000))).getProperties().get(0);
    }

    BookingRequest request(Property property, int daysFromToday, int nights, int guests) {
        return BookingRequest.builder()
                .guestName("Harsh")
                .propertyId(property.getId())
                .roomTypeId(property.getRoomTypes().get(0).getId())
                .checkIn(TODAY.plusDays(daysFromToday))
                .checkOut(TODAY.plusDays(daysFromToday + nights))
                .guests(guests)
                .build();
    }

    Booking book(Property property, int daysFromToday, int nights) {
        return bookingService.createBooking(request(property, daysFromToday, nights, 2));
    }

    Payment payByCard(Booking booking) {
        return bookingService.payForBooking(booking.getId(), card("4111111111111111"));
    }

    static PaymentRequest card(String cardNumber) {
        return PaymentRequest.builder().method("CARD").details(Map.of("cardNumber", cardNumber)).build();
    }

    static class MutableClock extends Clock {
        private volatile Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    static class FakePaymentGateway implements PaymentGateway {
        final AtomicInteger charges = new AtomicInteger();
        final AtomicInteger refunds = new AtomicInteger();
        volatile boolean declineCharges;
        volatile boolean failRefunds;

        @Override
        public GatewayResponse charge(String method, String instrument, BigDecimal amount) {
            charges.incrementAndGet();
            return declineCharges
                    ? new GatewayResponse(false, null, "declined")
                    : new GatewayResponse(true, "TXN-" + UUID.randomUUID(), "ok");
        }

        @Override
        public GatewayResponse refund(String transactionId, BigDecimal amount) {
            if (failRefunds) {
                return new GatewayResponse(false, null, "gateway down");
            }
            refunds.incrementAndGet();
            return new GatewayResponse(true, "RFND-" + UUID.randomUUID(), "ok");
        }
    }
}
