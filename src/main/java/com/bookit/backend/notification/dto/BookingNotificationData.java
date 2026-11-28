package com.bookit.backend.notification.dto;

import com.bookit.backend.model.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BookingNotificationData {

    private String name;
    private String email;

    private UUID bookingId;
    private BigDecimal totalAmount;
    private BookingStatus bookingStatus;

    private String movieTitle;

    private LocalDateTime showStartTime;
    private LocalDateTime showEndTime;

    private String theatreName;
    private String screenName;

    private List<String> seatNumbers;
}