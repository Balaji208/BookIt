package com.bookit.backend.service;

import com.bookit.backend.payload.payment.PaymentCreateRequest;
import com.bookit.backend.payload.payment.PaymentResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public interface PaymentService {
    PaymentResponse createPayment(
            UUID bookingId,
            PaymentCreateRequest paymentCreateRequest);

    PaymentResponse getPaymentDetails(UUID paymentId);

    List<PaymentResponse> getAllPaymentsForBooking(UUID bookingId);
}
