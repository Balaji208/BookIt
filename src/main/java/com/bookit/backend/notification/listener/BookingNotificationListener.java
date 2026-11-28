package com.bookit.backend.notification.listener;

import com.bookit.backend.notification.dto.BookingNotificationData;
import com.bookit.backend.notification.event.BookingCancelledEvent;
import com.bookit.backend.notification.event.BookingConfirmedEvent;
import com.bookit.backend.notification.event.PaymentSuccessfulEvent;
import com.bookit.backend.notification.service.BookingNotificationDataService;
import com.bookit.backend.notification.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
@RequiredArgsConstructor
public class BookingNotificationListener {

    private final BookingNotificationDataService notificationDataService;
    private final EmailNotificationService emailNotificationService;

    @Async("notificationExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleBookingConfirmed(BookingConfirmedEvent event){
        log.info(
                "Booking confirmed event received. bookingId={}",
                event.getBookingId()
        );
        BookingNotificationData data = notificationDataService
                .getBookingNotificationData(
                        event.getBookingId()
                );
        emailNotificationService.sendBookingConfirmationEmail(data);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentSuccessful(PaymentSuccessfulEvent event){
        log.info(
                "Payment successful event received. paymentId={} bookingId={}",
                event.getPaymentId(),
                event.getBookingId()
        );

        BookingNotificationData data = notificationDataService
                .getBookingNotificationData(
                        event.getBookingId()
                );
        emailNotificationService.sendPaymentSuccessEmail(data, event.getPaymentId());
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleBookingCancelled(BookingCancelledEvent event){
        log.info(
                "Booking cancelled event received. bookingId={}",
                event.getBookingId()
        );

        BookingNotificationData data = notificationDataService
                .getBookingNotificationData(
                        event.getBookingId()
                );
        emailNotificationService.sendBookingCancellationEmail(data);
    }
}
