package com.bookit.backend.service;

import com.bookit.backend.exception.ResourceNotFoundException;
import com.bookit.backend.model.*;
import com.bookit.backend.payload.payment.PaymentCreateRequest;
import com.bookit.backend.payload.payment.PaymentResponse;
import com.bookit.backend.payment.PaymentGateway;
import com.bookit.backend.payment.PaymentGatewayResponse;
import com.bookit.backend.repository.BookingRepository;
import com.bookit.backend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor

public class PaymentServiceImpl implements PaymentService{

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentPersistenceService paymentPersistenceService;
    private final UserService userService;


    @Override
    public PaymentResponse createPayment(
            UUID bookingId,
            PaymentCreateRequest paymentCreateRequest
    ) {

        // 1. Validate parameters
        if (paymentCreateRequest == null) {
            log.debug(
                    "Received null for paymentCreateRequest with booking id: {}",
                    bookingId
            );

            throw new IllegalArgumentException(
                    "Payment request cannot be null"
            );
        }

        if (bookingId == null) {
            log.debug("Booking id cannot be null");

            throw new IllegalArgumentException(
                    "Booking id cannot be null"
            );
        }

        log.debug(
                "Creating payment for booking id: {}",
                bookingId
        );


        // 2. Fetch booking
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> {

                    log.debug(
                            "Booking not found for id: {}",
                            bookingId
                    );

                    return new ResourceNotFoundException(
                            "Booking",
                            "BookingId",
                            bookingId.toString()
                    );
                });


        // 3. Validate booking status
        if (booking.getStatus() != BookingStatus.PENDING) {

            throw new IllegalStateException(
                    "Payment cannot be initiated for booking with status: "
                            + booking.getStatus()
            );
        }


        // 4. Validate ownership
        User loggedInUser = userService.getCurrentUser();

        if (!booking.getUser()
                .getUserId()
                .equals(loggedInUser.getUserId())) {

            throw new AccessDeniedException(
                    "You do not have access to this booking"
            );
        }


        /*
         * --------------------------------------------------
         * TRANSACTION A
         *
         * Create Payment with PENDING status
         *
         * Transaction commits inside
         * PaymentPersistenceService
         * --------------------------------------------------
         */
        Payment payment =
                paymentPersistenceService.createPendingPayment(
                        booking,
                        paymentCreateRequest
                );

        log.debug(
                "Payment created with id: {} for booking id: {}",
                payment.getPaymentId(),
                bookingId
        );


        /*
         * --------------------------------------------------
         * NO DATABASE TRANSACTION
         *
         * External payment gateway call
         * --------------------------------------------------
         */
        PaymentGatewayResponse gatewayResponse =
                paymentGateway.processPayment(
                        payment.getAmount(),
                        payment.getPaymentMethod()
                );


        /*
         * --------------------------------------------------
         * TRANSACTION B
         *
         * Update Payment
         * Update Booking if payment succeeds
         *
         * Both changes happen atomically inside
         * PaymentPersistenceService
         * --------------------------------------------------
         */

        PaymentStatus paymentStatus =
                gatewayResponse.isSuccessful()
                        ? PaymentStatus.SUCCESS
                        : PaymentStatus.FAILED;

        payment =
                paymentPersistenceService.completePayment(
                        payment.getPaymentId(),
                        bookingId,
                        paymentStatus,
                        gatewayResponse.getTransactionReference()
                );


        if (gatewayResponse.isSuccessful()) {

            log.debug(
                    "Payment successful for booking id: {}",
                    bookingId
            );

        } else {

            log.debug(
                    "Payment failed for booking id: {}",
                    bookingId
            );
        }


        // 8. Build response
        return mapToPaymentResponse(payment);
    }

    @Override
    public PaymentResponse getPaymentDetails(UUID paymentId) {
        if(paymentId == null) {
            log.debug("Payment Id should not be null");
            throw new IllegalArgumentException("Payment Id should not be null");
        }

        log.debug(
                "Fetching payment details for payment id: {}",
                paymentId
        );

        Payment payment = paymentRepository
                .findById(paymentId)
                .orElseThrow(() -> {
                    log.debug("Payment not found for id : {}", paymentId);
                    return new ResourceNotFoundException(
                           "Payment",
                           "paymentId",
                           paymentId.toString()
                    );
                });

        User loggedInUser = userService.getCurrentUser();

        if (!payment.getBooking()
                .getUser()
                .getUserId()
                .equals(loggedInUser.getUserId())) {

            throw new AccessDeniedException(
                    "You do not have access to this payment"
            );
        }

        return mapToPaymentResponse(payment);
    }

    @Override
    public List<PaymentResponse> getAllPaymentsForBooking(UUID bookingId) {
        if(bookingId == null) {
            log.debug("Booking Id should not be null");
            throw new IllegalArgumentException("Booking Id should not be null");
        }

        log.debug(
                "Fetching payment details for booking id: {}",
                bookingId
        );
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> {
                    log.debug("Booking not found for id : {}", bookingId);
                    return new ResourceNotFoundException(
                            "Booking",
                            "bookingId",
                            bookingId.toString()
                    );
                });

        User loggedInUser = userService.getCurrentUser();

        if(!booking.getUser()
                .getUserId()
                .equals(loggedInUser.getUserId())) {
            throw new AccessDeniedException(
                    "You do not have access to this payment"
            );
        }

        List<Payment> payments =
                paymentRepository.findAllByBookingBookingId(bookingId);

        List<PaymentResponse> paymentResponses =
                payments
                        .stream()
                        .map(this::mapToPaymentResponse)
                        .toList();
        return paymentResponses;
    }

    private PaymentResponse mapToPaymentResponse(
            Payment payment
    ) {

        PaymentResponse response = new PaymentResponse();

        response.setPaymentId(
                payment.getPaymentId()
        );

        response.setBookingId(
                payment.getBooking().getBookingId()
        );

        response.setAmount(
                payment.getAmount()
        );

        response.setPaymentStatus(
                payment.getPaymentStatus()
        );

        response.setPaymentMethod(
                payment.getPaymentMethod()
        );

        response.setTransactionReference(
                payment.getTransactionReference()
        );

        response.setCreatedAt(
                payment.getCreatedAt()
        );

        response.setUpdatedAt(
                payment.getUpdatedAt()
        );

        return response;
    }
}
