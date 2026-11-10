package com.bookit.backend.controller;

import com.bookit.backend.payload.PageResponse;
import com.bookit.backend.payload.payment.PaymentCreateRequest;
import com.bookit.backend.payload.payment.PaymentResponse;
import com.bookit.backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v4")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/bookings/{bookingId}/payments")
    private ResponseEntity<PaymentResponse> createPayment(
            @PathVariable UUID bookingId,
            @RequestBody PaymentCreateRequest paymentCreateRequest
    ) {
        PaymentResponse paymentResponse =
                paymentService.createPayment(
                        bookingId,
                        paymentCreateRequest
                );
        return new ResponseEntity<>(paymentResponse, HttpStatus.CREATED);
    }

    @GetMapping("/payments/{paymentId}")
    private ResponseEntity<PaymentResponse> getPaymentDetails(@PathVariable UUID paymentId) {
        PaymentResponse paymentResponse =
                paymentService.getPaymentDetails(paymentId);
        return new ResponseEntity<>(paymentResponse, HttpStatus.OK);
    }

    @GetMapping("bookings/{bookingId}/payments")
    private ResponseEntity<List<PaymentResponse>> getAllPaymentsForBooking(
            @PathVariable UUID bookingId
    ) {
        List<PaymentResponse> paymentResponses =
                paymentService.getAllPaymentsForBooking(bookingId);
        return new ResponseEntity<>(paymentResponses, HttpStatus.OK);
    }
}
