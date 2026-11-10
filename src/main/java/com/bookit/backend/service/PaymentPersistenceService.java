package com.bookit.backend.service;

import com.bookit.backend.model.*;
import com.bookit.backend.payload.payment.PaymentCreateRequest;
import com.bookit.backend.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentPersistenceService {

    private final PaymentRepository paymentRepository;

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
            Payment payment,
            Booking booking,
            PaymentStatus paymentStatus,
            String transactionReference
    ) {
        if (payment == null) {
            log.debug("Payment cannot be null");
            throw new IllegalArgumentException(
                    "Payment cannot be null"
            );
        }

        if (booking == null) {
            log.debug("Booking cannot be null");
            throw new IllegalArgumentException(
                    "Booking cannot be null"
            );
        }

        if (paymentStatus == null) {
            log.debug("Payment status cannot be null");
            throw new IllegalArgumentException(
                    "Payment status cannot be null"
            );
        }

        if (transactionReference == null) {
            log.debug("Transaction reference cannot be null");
            throw new IllegalArgumentException(
                    "Transaction reference cannot be null"
            );
        }

        payment.setPaymentStatus(paymentStatus);
        payment.setTransactionReference(transactionReference);

        if (paymentStatus == PaymentStatus.SUCCESS) {
            booking.setStatus(BookingStatus.CONFIRMED);
        }

        return paymentRepository.save(payment);
    }

}
