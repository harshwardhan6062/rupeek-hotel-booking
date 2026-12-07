package com.rupeek.hotelbooking.service;

import com.rupeek.hotelbooking.dto.PaymentRequest;
import com.rupeek.hotelbooking.exception.PaymentGatewayException;
import com.rupeek.hotelbooking.exception.ResourceNotFoundException;
import com.rupeek.hotelbooking.gateway.GatewayResponse;
import com.rupeek.hotelbooking.gateway.PaymentGateway;
import com.rupeek.hotelbooking.model.Booking;
import com.rupeek.hotelbooking.model.Payment;
import com.rupeek.hotelbooking.repository.PaymentRepository;
import com.rupeek.hotelbooking.strategy.payment.PaymentStrategy;
import com.rupeek.hotelbooking.strategy.payment.PaymentStrategyFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Handles money movement only. Booking state and inventory are owned by BookingService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentStrategyFactory paymentStrategyFactory;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    public void validate(PaymentRequest request) {
        paymentStrategyFactory.getStrategy(request.getMethod()).validate(details(request));
    }

    /**
     * Charges the booking amount. The caller is expected to hold the booking lock.
     */
    public Payment charge(Booking booking, PaymentRequest request) {
        PaymentStrategy strategy = paymentStrategyFactory.getStrategy(request.getMethod());
        Payment payment = paymentRepository.save(Payment.builder()
                .id(UUID.randomUUID().toString())
                .bookingId(booking.getId())
                .method(strategy.getPaymentMethod())
                .amount(booking.getTotalAmount())
                .createdAt(LocalDateTime.now(clock))
                .build());

        GatewayResponse response = strategy.pay(details(request), booking.getTotalAmount());
        if (response.isSuccess()) {
            payment.markSuccess(response.getTransactionId());
        } else {
            payment.markFailed();
        }
        paymentRepository.save(payment);
        log.info("Payment {} for booking {} is {}", payment.getId(), booking.getId(), payment.getStatus());
        return payment;
    }

    public void refund(String paymentId, BigDecimal amount) {
        if (amount.signum() <= 0) {
            return;
        }
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));
        GatewayResponse response = paymentGateway.refund(payment.getTransactionId(), amount);
        if (!response.isSuccess()) {
            throw new PaymentGatewayException("Refund failed: " + response.getMessage());
        }
        payment.recordRefund(amount);
        paymentRepository.save(payment);
    }

    private Map<String, String> details(PaymentRequest request) {
        return request.getDetails() == null ? Map.of() : request.getDetails();
    }
}
