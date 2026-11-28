package com.bookit.backend.notification.service;

import com.bookit.backend.exception.ResourceNotFoundException;
import com.bookit.backend.model.Booking;
import com.bookit.backend.model.Seat;
import com.bookit.backend.notification.dto.BookingNotificationData;
import com.bookit.backend.repository.BookingRepository;
import com.bookit.backend.repository.BookingSeatRepository;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingNotificationDataService {

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;

    @Transactional(readOnly = true)
    public BookingNotificationData getBookingNotificationData(
            UUID bookingId
    ) {
        if(bookingId == null) {
            throw new IllegalArgumentException("Booking id should not be null");
        }
        
        // Fetch booking and related entities
        Booking booking = bookingRepository
                .findBookingForNotification(bookingId)
                .orElseThrow(() -> {
                    log.debug("Booking not found for id:{}", bookingId);
                    return new ResourceNotFoundException(
                            "Booking",
                            "BookingId",
                            bookingId
                    );
                });

        // Fetch and map booked seats
        List<String> seatNumbers = bookingSeatRepository
                .findAllByBookingIdForNotification(bookingId)
                .stream()
                .map(bookingSeat ->
                    bookingSeat.getSeat().getRowLabel() +
                            bookingSeat.getSeat().getSeatNumber()
                )
                .toList();
        return new BookingNotificationData(
                booking.getUser().getName(),
                booking.getUser().getEmail(),
                bookingId,
                booking.getTotalAmount(),
                booking.getStatus(),
                booking.getShow().getMovie().getTitle(),
                booking.getShow().getStartTime(),
                booking.getShow().getEndTime(),
                booking.getShow().getScreen()
                        .getTheatre().getName(),
                booking.getShow().getScreen().getName(),
                seatNumbers
        );
    }
}
