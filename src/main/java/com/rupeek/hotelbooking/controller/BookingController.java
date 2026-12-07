package com.rupeek.hotelbooking.controller;

import com.rupeek.hotelbooking.dto.BookingRequest;
import com.rupeek.hotelbooking.dto.BookingResponse;
import com.rupeek.hotelbooking.dto.PaymentRequest;
import com.rupeek.hotelbooking.dto.PaymentResponse;
import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.model.PaymentStatus;
import com.rupeek.hotelbooking.service.BookingService;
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
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingResponse.from(bookingService.createBooking(request)));
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable String bookingId) {
        return ResponseEntity.ok(BookingResponse.from(bookingService.getBooking(bookingId)));
    }

    /**
     * Returns 201 when the payment succeeds and 402 when the gateway declines it.
     */
    @PostMapping("/{bookingId}/payments")
    public ResponseEntity<PaymentResponse> makePayment(@PathVariable String bookingId,
                                                       @Valid @RequestBody PaymentRequest request) {
        Payment payment = bookingService.payForBooking(bookingId, request);
        HttpStatus status = payment.getStatus() == PaymentStatus.SUCCESS ? HttpStatus.CREATED : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(PaymentResponse.from(payment));
    }

    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable String bookingId) {
        return ResponseEntity.ok(BookingResponse.from(bookingService.cancelBooking(bookingId)));
    }
}
