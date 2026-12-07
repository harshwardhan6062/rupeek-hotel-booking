package com.rupeek.hotelbooking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rupeek.hotelbooking.dto.BookingRequest;
import com.rupeek.hotelbooking.dto.PaymentRequest;
import com.rupeek.hotelbooking.exception.BadRequestException;
import com.rupeek.hotelbooking.exception.InvalidBookingStateException;
import com.rupeek.hotelbooking.exception.PaymentGatewayException;
import com.rupeek.hotelbooking.exception.ResourceNotFoundException;
import com.rupeek.hotelbooking.exception.RoomNotAvailableException;
import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.BookingStatus;
import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.model.PaymentStatus;
import com.rupeek.hotelbooking.model.Property;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class BookingServiceTest {

    private final ServiceTestFixture fixture = new ServiceTestFixture();
    private final BookingService bookingService = fixture.bookingService;
    private final Property property = fixture.onboardHotel(1);

    private Booking book(int daysFromToday, int nights) {
        return fixture.book(property, daysFromToday, nights);
    }

    private void bookAgainToProveRoomIsFree(int daysFromToday, int nights) {
        book(daysFromToday, nights);
    }

    private static void assertAmount(long expected, BigDecimal actual) {
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    void shouldCreatePendingBookingWithTotalPrice() {
        Booking booking = book(5, 3);

        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getStatus());
        assertAmount(15000, booking.getTotalAmount());
    }

    @Test
    void shouldRejectInvalidBookings() {
        book(5, 3);

        assertThrows(RoomNotAvailableException.class, () -> book(7, 2));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(fixture.request(property, -1, 2, 2)));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(fixture.request(property, 10, 0, 2)));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(fixture.request(property, 10, 2, 3)));
        BookingRequest unknownRoom = fixture.request(property, 10, 2, 2);
        unknownRoom.setRoomTypeId("unknown");
        assertThrows(ResourceNotFoundException.class, () -> bookingService.createBooking(unknownRoom));
    }

    @Test
    void shouldConfirmBookingOnSuccessfulPayment() {
        Booking booking = book(5, 2);
        Payment payment = fixture.payByCard(booking);

        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(payment.getId(), booking.getPaymentId());
        assertThrows(InvalidBookingStateException.class, () -> fixture.payByCard(booking));
        assertEquals(1, fixture.gateway.charges.get());
    }

    @Test
    void shouldFailBookingAndReleaseRoomOnDeclinedPayment() {
        Booking booking = book(5, 2);
        fixture.gateway.declineCharges = true;

        Payment payment = fixture.payByCard(booking);

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(BookingStatus.PAYMENT_FAILED, booking.getStatus());
        bookAgainToProveRoomIsFree(5, 2);
    }

    @Test
    void shouldSupportAllPaymentMethods() {
        Booking upiBooking = book(5, 1);
        Booking walletBooking = book(7, 1);
        bookingService.payForBooking(upiBooking.getId(),
                PaymentRequest.builder().method("upi").details(Map.of("vpa", "harsh@okaxis")).build());
        bookingService.payForBooking(walletBooking.getId(),
                PaymentRequest.builder().method("WALLET").details(Map.of("walletId", "wallet-1")).build());

        assertEquals(BookingStatus.CONFIRMED, upiBooking.getStatus());
        assertEquals(BookingStatus.CONFIRMED, walletBooking.getStatus());
    }

    @Test
    void shouldRejectInvalidPaymentRequests() {
        Booking booking = book(5, 1);

        assertThrows(BadRequestException.class, () -> bookingService.payForBooking(booking.getId(),
                PaymentRequest.builder().method("UPI").details(Map.of("vpa", "invalid")).build()));
        assertThrows(BadRequestException.class, () -> bookingService.payForBooking(booking.getId(),
                PaymentRequest.builder().method("CARD").details(Map.of()).build()));
        assertThrows(BadRequestException.class, () -> bookingService.payForBooking(booking.getId(),
                PaymentRequest.builder().method("BITCOIN").build()));
        assertThrows(ResourceNotFoundException.class, () -> bookingService.payForBooking("unknown",
                PaymentRequest.builder().method("BITCOIN").build()));
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getStatus());
        assertEquals(0, fixture.gateway.charges.get());
    }

    @Test
    void shouldGiveFullRefundWhenCancelledEarly() {
        Booking booking = book(5, 2);
        Payment payment = fixture.payByCard(booking);

        Booking cancelled = bookingService.cancelBooking(booking.getId());

        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        assertAmount(10000, cancelled.getRefundAmount());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        bookAgainToProveRoomIsFree(5, 2);
    }

    @Test
    void shouldGivePartialRefundWhenCancelledLate() {
        Booking booking = book(1, 2);
        Payment payment = fixture.payByCard(booking);

        assertAmount(5000, bookingService.cancelBooking(booking.getId()).getRefundAmount());
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, payment.getStatus());
        assertAmount(5000, payment.getRefundedAmount());
    }

    @Test
    void shouldCancelUnpaidBookingWithoutRefund() {
        Booking booking = book(5, 2);

        assertAmount(0, bookingService.cancelBooking(booking.getId()).getRefundAmount());
        assertEquals(0, fixture.gateway.refunds.get());
        bookAgainToProveRoomIsFree(5, 2);
    }

    @Test
    void shouldRejectInvalidCancellations() {
        Booking booking = book(5, 2);
        bookingService.cancelBooking(booking.getId());
        assertThrows(InvalidBookingStateException.class, () -> bookingService.cancelBooking(booking.getId()));

        Booking paidCheckInToday = book(0, 1);
        fixture.payByCard(paidCheckInToday);
        assertThrows(InvalidBookingStateException.class, () -> bookingService.cancelBooking(paidCheckInToday.getId()));
        assertEquals(BookingStatus.CONFIRMED, paidCheckInToday.getStatus());
    }

    @Test
    void shouldAllowReleasingUnpaidHoldOnCheckInDay() {
        Booking unpaid = book(0, 1);

        assertEquals(BookingStatus.CANCELLED, bookingService.cancelBooking(unpaid.getId()).getStatus());
        bookAgainToProveRoomIsFree(0, 1);
    }

    @Test
    void shouldRejectPaymentAfterHoldWindowEvenBeforeExpiryJobRuns() {
        Booking booking = book(5, 2);
        fixture.clock.advance(Duration.ofMinutes(16));

        assertThrows(InvalidBookingStateException.class, () -> fixture.payByCard(booking));
        assertEquals(BookingStatus.EXPIRED, booking.getStatus());
        assertEquals(0, fixture.gateway.charges.get());
        bookAgainToProveRoomIsFree(5, 2);
    }

    @Test
    void shouldKeepBookingConfirmedWhenRefundFails() {
        Booking booking = book(5, 2);
        fixture.payByCard(booking);
        fixture.gateway.failRefunds = true;

        assertThrows(PaymentGatewayException.class, () -> bookingService.cancelBooking(booking.getId()));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertThrows(RoomNotAvailableException.class, () -> book(5, 2));
    }

    @Test
    void shouldExpireUnpaidBookingsAfterHoldWindow() {
        Booking unpaid = book(5, 2);
        Booking paid = book(8, 1);
        fixture.payByCard(paid);

        fixture.clock.advance(Duration.ofMinutes(10));
        bookingService.expireUnpaidBookings();
        assertEquals(BookingStatus.PENDING_PAYMENT, unpaid.getStatus());

        fixture.clock.advance(Duration.ofMinutes(6));
        bookingService.expireUnpaidBookings();
        assertEquals(BookingStatus.EXPIRED, unpaid.getStatus());
        assertEquals(BookingStatus.CONFIRMED, paid.getStatus());
        assertThrows(InvalidBookingStateException.class, () -> fixture.payByCard(unpaid));
        bookAgainToProveRoomIsFree(5, 2);
    }

    @Test
    void shouldChargeOnlyOnceForConcurrentPayments() throws InterruptedException {
        Booking booking = book(5, 2);

        runConcurrently(10, () -> fixture.payByCard(booking));

        assertEquals(1, fixture.gateway.charges.get());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
    }

    @Test
    void shouldKeepStateConsistentWhenPaymentRacesCancellation() throws InterruptedException {
        Booking booking = book(5, 2);

        runConcurrently(2, () -> fixture.payByCard(booking), () -> bookingService.cancelBooking(booking.getId()));

        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        bookAgainToProveRoomIsFree(5, 2);
    }

    private void runConcurrently(int threads, Runnable... actions) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < threads; i++) {
            Runnable action = actions[i % actions.length];
            executor.submit(() -> {
                try {
                    start.await();
                    action.run();
                } catch (InvalidBookingStateException expected) {
                    // losers of the race get a 409
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "threads did not finish");
    }
}
