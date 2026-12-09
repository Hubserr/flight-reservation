package com.witkowski.flightreservation.mail;

import com.witkowski.flightreservation.event.ReservationCancelledEvent;
import com.witkowski.flightreservation.event.ReservationCreatedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class EmailService {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final JavaMailSender mailSender;
    private final String fromAddress;


    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }
    public void sendReservationConfirmation(ReservationCreatedEvent event) {
        String subject = "Reservation confirmation " + event.reservationNumber();
        String body = """
                Hello %s,

                Your reservation has been confirmed.
                Reservation number: %s
                Flight: %s
                Departure: %s
                Seat: %d
                """.formatted(
                event.passengerFullName(),
                event.reservationNumber(),
                event.flightNumber(),
                event.departureTime().format(DATE_FORMATTER),
                event.seatNumber()
        );
        sendEmail(event.passengerEmail(), subject, body);
    }

    public void sendReservationCancellation(ReservationCancelledEvent event) {
        String subject = "Reservation cancelled " + event.reservationNumber();
        String body = """
                Hello %s,

                Your reservation has been cancelled.
                Reservation number: %s
                Flight: %s
                Departure: %s
                """.formatted(
                event.passengerFullName(),
                event.reservationNumber(),
                event.flightNumber(),
                event.departureTime().format(DATE_FORMATTER)
        );
        sendEmail(event.passengerEmail(), subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
