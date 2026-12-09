package com.witkowski.flightreservation.mail;

import com.witkowski.flightreservation.event.ReservationCancelledEvent;
import com.witkowski.flightreservation.event.ReservationCreatedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Captor
    private ArgumentCaptor<SimpleMailMessage> messageCaptor;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, "noreply@flights.local");
    }

    @Test
    void shouldSendConfirmationWithReservationDetails() {
        ReservationCreatedEvent event = new ReservationCreatedEvent(
                "RES-ABC123",
                "LO281",
                LocalDateTime.of(2027, 3, 15, 8, 30),
                12,
                "jan.kowalski@example.com",
                "Jan Kowalski"
        );

        emailService.sendReservationConfirmation(event);

        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertThat(message.getFrom()).isEqualTo("noreply@flights.local");
        assertThat(message.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(message.getSubject()).contains("RES-ABC123");
        assertThat(message.getText())
                .contains("Jan Kowalski")
                .contains("RES-ABC123")
                .contains("LO281")
                .contains("2027-03-15 08:30")
                .contains("12");
    }

    @Test
    void shouldSendCancellationWithReservationDetails() {
        ReservationCancelledEvent event = new ReservationCancelledEvent(
                "RES-ABC123",
                "LO281",
                LocalDateTime.of(2027, 3, 15, 8, 30),
                "jan.kowalski@example.com",
                "Jan Kowalski"
        );

        emailService.sendReservationCancellation(event);

        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertThat(message.getFrom()).isEqualTo("noreply@flights.local");
        assertThat(message.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(message.getSubject()).contains("RES-ABC123");
        assertThat(message.getText())
                .contains("Jan Kowalski")
                .contains("RES-ABC123")
                .contains("LO281")
                .contains("2027-03-15 08:30")
                .contains("cancelled");
    }
}
