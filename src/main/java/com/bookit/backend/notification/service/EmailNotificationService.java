package com.bookit.backend.notification.service;

import com.bookit.backend.notification.dto.BookingNotificationData;
import com.bookit.backend.repository.BookingRepository;
import com.bookit.backend.repository.BookingSeatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationService {

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;

    private final JavaMailSender mailSender;

    @Value("${bookit.mail.from:${spring.mail.username}}")
    private String fromEmail;

    private static final DateTimeFormatter SHOW_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public void sendBookingConfirmationEmail(
            BookingNotificationData data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "Booking notification data cannot be null"
            );
        }

        String seats = data.getSeatNumbers() == null
                || data.getSeatNumbers().isEmpty()
                ? "Not available"
                : String.join(", ", data.getSeatNumbers());

        String showStartTime = data.getShowStartTime()
                .format(SHOW_TIME_FORMATTER);

        String showEndTime = data.getShowEndTime()
                .format(SHOW_TIME_FORMATTER);

        String subject = "Booking Confirmed - BookIt";

        String body = """
                Hi %s,

                Great news! Your movie ticket booking has been confirmed.

                BOOKING DETAILS
                ------------------------------
                Booking ID    : %s
                Movie         : %s
                Theatre       : %s
                Screen        : %s
                Seats         : %s

                Show Starts   : %s
                Show Ends     : %s

                Amount Paid   : %s
                Status        : CONFIRMED

                ------------------------------

                Thank you for choosing BookIt!

                Enjoy your movie!

                Regards,
                Team BookIt
                """.formatted(
                data.getName(),
                data.getBookingId(),
                data.getMovieTitle(),
                data.getTheatreName(),
                data.getScreenName(),
                seats,
                showStartTime,
                showEndTime,
                data.getTotalAmount().toPlainString()
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(data.getEmail());
        message.setSubject(subject);
        message.setText(body);


        sendEmail(
                message,
                "BOOKING CONFIRMATION",
                data.getBookingId(),
                null
        );

        log.info(
                "Booking confirmation email sent. bookingId={}",
                data.getBookingId()
        );

    }

    public void sendPaymentSuccessEmail(
            BookingNotificationData data,
            UUID paymentId
    ) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Booking notification data cannot be null"
            );
        }

        String seats = data.getSeatNumbers() == null
                || data.getSeatNumbers().isEmpty()
                ? "Not available"
                : String.join(", ", data.getSeatNumbers());

        String showStartTime = data.getShowStartTime()
                .format(SHOW_TIME_FORMATTER);

        String showEndTime = data.getShowEndTime()
                .format(SHOW_TIME_FORMATTER);

        String subject = "Payment Successful - BookIt";

        String body = """
            Hi %s,

            Your payment has been successfully received!

            Here are your payment and booking details.

            PAYMENT DETAILS
            ------------------------------
            Booking ID    : %s
            Payment ID    : %s
            Amount Paid   : %s
            Payment Status: SUCCESS

            BOOKING DETAILS
            ------------------------------
            Movie         : %s
            Theatre       : %s
            Screen        : %s
            Seats         : %s

            Show Starts   : %s
            Show Ends     : %s

            Booking Status: CONFIRMED

            ------------------------------

            Thank you for choosing BookIt!

            Enjoy your movie!

            Regards,
            Team BookIt
            """.formatted(
                data.getName(),
                paymentId,
                data.getBookingId(),
                data.getTotalAmount().toPlainString(),
                data.getMovieTitle(),
                data.getTheatreName(),
                data.getScreenName(),
                seats,
                showStartTime,
                showEndTime
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(data.getEmail());
        message.setSubject(subject);
        message.setText(body);

        sendEmail(
                message,
                "PAYMENT SUCCESS",
                data.getBookingId(),
                paymentId
        );

        log.info(
                "Payment success email sent. bookingId={}",
                data.getBookingId()
        );
    }

    public void sendBookingCancellationEmail(
            BookingNotificationData data
    ) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Booking notification data cannot be null"
            );
        }

        String seats = data.getSeatNumbers() == null
                || data.getSeatNumbers().isEmpty()
                ? "Not available"
                : String.join(", ", data.getSeatNumbers());

        String showStartTime = data.getShowStartTime()
                .format(SHOW_TIME_FORMATTER);

        String showEndTime = data.getShowEndTime()
                .format(SHOW_TIME_FORMATTER);

        String subject = "Booking Cancelled - BookIt";

        String body = """
            Hi %s,

            Your movie ticket booking has been successfully cancelled.

            CANCELLED BOOKING DETAILS
            ------------------------------
            Booking ID    : %s
            Movie         : %s
            Theatre       : %s
            Screen        : %s
            Seats         : %s

            Show Starts   : %s
            Show Ends     : %s

            Booking Amount: %s
            Booking Status: CANCELLED

            ------------------------------

            If you have questions regarding this cancellation,
            please contact the BookIt support team.

            Thank you for choosing BookIt.

            Regards,
            Team BookIt
            """.formatted(
                data.getName(),
                data.getBookingId(),
                data.getMovieTitle(),
                data.getTheatreName(),
                data.getScreenName(),
                seats,
                showStartTime,
                showEndTime,
                data.getTotalAmount().toPlainString()
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(data.getEmail());
        message.setSubject(subject);
        message.setText(body);

        sendEmail(
                message,
                "PAYMENT SUCCESS",
                data.getBookingId(),
                null
        );

        log.info(
                "Booking cancellation email sent. bookingId={}",
                data.getBookingId()
        );
    }


    private synchronized void sendEmail(
            SimpleMailMessage message,
            String notificationType,
            UUID bookingId,
            UUID paymentId
    ) {

        log.info(
                "Attempting email submission. type={} bookingId={} paymentId={} thread={}",
                notificationType,
                bookingId,
                paymentId,
                Thread.currentThread().getName()
        );

        try {

            mailSender.send(message);

            log.info(
                    "Email submitted successfully. type={} bookingId={} paymentId={}",
                    notificationType,
                    bookingId,
                    paymentId
            );

        } catch (MailException exception) {

            log.error(
                    "Email submission failed. type={} bookingId={} paymentId={} subject={}",
                    notificationType,
                    bookingId,
                    paymentId,
                    message.getSubject(),
                    exception
            );

            throw exception;

        } finally {

            try {
                log.debug("Applying email sending delay");

                Thread.sleep(11000);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                log.warn(
                        "Email sending delay interrupted. type={} bookingId={}",
                        notificationType,
                        bookingId,
                        exception
                );
            }
        }
    }
}
