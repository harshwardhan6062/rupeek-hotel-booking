package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.BookingRequest;
import com.rupeek.hotelbooking.dto.PaymentRequest;
import com.rupeek.hotelbooking.exception.BadRequestException;
import com.rupeek.hotelbooking.exception.InvalidBookingStateException;
import com.rupeek.hotelbooking.exception.ResourceNotFoundException;
import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.BookingStatus;
import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.model.PaymentStatus;
import com.rupeek.hotelbooking.model.Property;
import com.rupeek.hotelbooking.model.RoomType;
import com.rupeek.hotelbooking.repository.BookingRepository;
import com.rupeek.hotelbooking.repository.PropertyRepository;
import com.rupeek.hotelbooking.strategy.cancellation.CancellationPolicy;
import com.rupeek.hotelbooking.util.DateUtils;
import com.rupeek.hotelbooking.util.LockManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Owns the booking lifecycle. All state changes for a booking happen under that booking's lock,
 * so payment, cancellation and expiry can't race each other.
 */
@Slf4j
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final CancellationPolicy cancellationPolicy;
    private final LockManager lockManager;
    private final Clock clock;
    private final Duration paymentHold;

    public BookingService(BookingRepository bookingRepository, PropertyRepository propertyRepository,
                          InventoryService inventoryService, PaymentService paymentService,
                          CancellationPolicy cancellationPolicy, LockManager lockManager, Clock clock,
                          @Value("${booking.payment-hold-minutes:15}") long paymentHoldMinutes) {
        this.bookingRepository = bookingRepository;
        this.propertyRepository = propertyRepository;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.cancellationPolicy = cancellationPolicy;
        this.lockManager = lockManager;
        this.clock = clock;
        this.paymentHold = Duration.ofMinutes(paymentHoldMinutes);
    }

    public Booking createBooking(BookingRequest request) {
        DateUtils.validateStay(request.getCheckIn(), request.getCheckOut());
        if (request.getCheckIn().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("checkIn cannot be in the past");
        }
        if (request.getGuests() < 1) {
            throw new BadRequestException("guests must be at least 1");
        }

        Property property = propertyRepository.findById(request.getPropertyId())
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + request.getPropertyId()));
        RoomType roomType = property.findRoomType(request.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found: " + request.getRoomTypeId()));
        if (request.getGuests() > roomType.getMaxGuests()) {
            throw new BadRequestException(roomType.getName() + " allows at most " + roomType.getMaxGuests() + " guests");
        }

        // holds the room until payment succeeds; released on payment failure, expiry or cancellation
        inventoryService.reserveRoom(roomType, request.getCheckIn(), request.getCheckOut());

        Booking booking = Booking.builder()
                .id(UUID.randomUUID().toString())
                .guestName(request.getGuestName())
                .propertyId(property.getId())
                .roomTypeId(roomType.getId())
                .checkIn(request.getCheckIn())
                .checkOut(request.getCheckOut())
                .guests(request.getGuests())
                .totalAmount(roomType.calculatePrice(DateUtils.nights(request.getCheckIn(), request.getCheckOut())))
                .createdAt(LocalDateTime.now(clock))
                .build();
        bookingRepository.save(booking);
        log.info("Created booking {} for property {}", booking.getId(), property.getId());
        return booking;
    }

    public Booking getBooking(String bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
    }

    /**
     * The payment result drives the booking: success confirms it, a decline fails it and frees the room.
     */
    public Payment payForBooking(String bookingId, PaymentRequest request) {
        getBooking(bookingId);
        paymentService.validate(request);

        return lockManager.withLock(lockKey(bookingId), () -> {
            Booking booking = getBooking(bookingId);
            if (booking.getStatus() == BookingStatus.PENDING_PAYMENT && isHoldExpired(booking)) {
                // don't wait for the next expiry run: the hold is over, so release the room now
                closeAndReleaseRoom(booking, Booking::expire);
            }
            booking.validateTransition(BookingStatus.CONFIRMED);

            // the lock is per booking, so a slow gateway only holds up requests for this same booking
            Payment payment = paymentService.charge(booking, request);
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                booking.confirm(payment.getId());
                bookingRepository.save(booking);
            } else {
                closeAndReleaseRoom(booking, Booking::markPaymentFailed);
            }
            return payment;
        });
    }

    public Booking cancelBooking(String bookingId) {
        return lockManager.withLock(lockKey(bookingId), () -> {
            Booking booking = getBooking(bookingId);
            booking.validateTransition(BookingStatus.CANCELLED);
            // the policy applies to confirmed bookings; an unpaid hold can always be released
            if (booking.getStatus() == BookingStatus.CONFIRMED && !cancellationPolicy.isCancellable(booking)) {
                throw new InvalidBookingStateException("Booking " + bookingId + " can no longer be cancelled");
            }

            BigDecimal refund = BigDecimal.ZERO;
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                refund = cancellationPolicy.calculateRefund(booking);
                paymentService.refund(booking.getPaymentId(), refund);
            }

            BigDecimal finalRefund = refund;
            closeAndReleaseRoom(booking, b -> b.cancel(finalRefund));
            log.info("Cancelled booking {} with refund {}", bookingId, refund);
            return booking;
        });
    }

    @Scheduled(fixedDelayString = "${booking.expiry-check-interval-ms:60000}")
    public void expireUnpaidBookings() {
        int expired = 0;
        for (Booking candidate : bookingRepository.findByStatus(BookingStatus.PENDING_PAYMENT)) {
            if (isHoldExpired(candidate) && expireIfStillPending(candidate.getId())) {
                expired++;
            }
        }
        if (expired > 0) {
            log.info("Expired {} unpaid bookings", expired);
        }
    }

    private boolean expireIfStillPending(String bookingId) {
        return lockManager.withLock(lockKey(bookingId), () -> {
            Booking booking = getBooking(bookingId);
            if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
                return false;
            }
            closeAndReleaseRoom(booking, Booking::expire);
            return true;
        });
    }

    private boolean isHoldExpired(Booking booking) {
        return booking.getCreatedAt().plus(paymentHold).isBefore(LocalDateTime.now(clock));
    }

    /**
     * Single place where a booking leaves a room-holding state, so the room is always released.
     */
    private void closeAndReleaseRoom(Booking booking, Consumer<Booking> transition) {
        transition.accept(booking);
        inventoryService.releaseRoom(booking.getRoomTypeId(), booking.getCheckIn(), booking.getCheckOut());
        bookingRepository.save(booking);
    }

    private static String lockKey(String bookingId) {
        return "booking:" + bookingId;
    }
}
