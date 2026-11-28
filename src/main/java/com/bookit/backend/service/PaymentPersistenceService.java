package com.bookit.backend.service;

import com.bookit.backend.exception.ResourceNotFoundException;
import com.bookit.backend.model.*;
import com.bookit.backend.notification.event.BookingConfirmedEvent;
import com.bookit.backend.notification.event.PaymentSuccessfulEvent;
import com.bookit.backend.payload.payment.PaymentCreateRequest;
import com.bookit.backend.repository.BookingRepository;
import com.bookit.backend.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentPersistenceService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Payment createPendingPayment(
            Booking booking,
            PaymentCreateRequest paymentCreateRequest
    ) {

        if (booking == null) {
            log.debug("Booking cannot be null");
            throw new IllegalArgumentException(
                    "Booking cannot be null"
            );
        }

        if (paymentCreateRequest == null) {
            log.debug("Payment request cannot be null");
            throw new IllegalArgumentException(
                    "Payment request cannot be null"
            );
        }

        if (paymentCreateRequest.getPaymentMethod() == null) {
            log.debug("Payment method cannot be null");
            throw new IllegalArgumentException(
                    "Payment method cannot be null"
            );
        }

        Payment payment = new Payment();

        payment.setBooking(booking);
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentMethod(
                paymentCreateRequest.getPaymentMethod()
        );
        payment.setPaymentStatus(
                PaymentStatus.PENDING
        );
        payment.setTransactionReference(null);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment completePayment(
            UUID paymentId,
            UUID bookingId,
            PaymentStatus paymentStatus,
            String transactionReference
    ) {
        // Entity's ids are passed instead of entity to avoid detached-entity issue
        // 1. Validate parameters
        if (paymentId == null) {
            throw new IllegalArgumentException(
                    "Payment ID cannot be null"
            );
        }

        if (bookingId == null) {
            throw new IllegalArgumentException(
                    "Booking ID cannot be null"
            );
        }

        if (paymentStatus == null) {
            throw new IllegalArgumentException(
                    "Payment status cannot be null"
            );
        }



        // 2. Fetch Payment inside Transaction B
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> {
                    log.debug("Payment with id : {} not exist", paymentId);
                    return
                            new ResourceNotFoundException(
                                    "Payment", "PaymentId", paymentId
                            );
                });

        // 2. Fetch Booking inside Transaction B
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(()->{
                    log.debug("Booking with id : {} not exist", bookingId);
                    return
                            new ResourceNotFoundException(
                                    "Booking", "BookingId", bookingId
                            );
                });

        // 4. Verify that the payment belongs to this booking
        if (!payment.getBooking().getBookingId().equals(bookingId)) {
            throw new IllegalArgumentException(
                    "Payment does not belong to the specified booking"
            );
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be completed"
            );
        }

        // 5. Validate transaction reference for successful payment
        if (paymentStatus == PaymentStatus.SUCCESS
                && transactionReference == null) {
            throw new IllegalArgumentException(
                    "Transaction reference cannot be null for successful payment"
            );
        }

        // 6. Update Payment
        payment.setPaymentStatus(paymentStatus);
        payment.setTransactionReference(transactionReference);

        // 7. Update Booking only if payment succeeds
        if (paymentStatus == PaymentStatus.SUCCESS) {
            booking.setStatus(BookingStatus.CONFIRMED);

            // Publish payment successful event
            eventPublisher.publishEvent(
                    new PaymentSuccessfulEvent(
                        paymentId, bookingId
                    )
            );

            // Publish booking confirmed event
            eventPublisher.publishEvent(
                    new BookingConfirmedEvent(bookingId)
            );
        }



        return payment;
    }

}
