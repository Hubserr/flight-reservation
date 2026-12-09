package com.witkowski.flightreservation.mail;

import com.witkowski.flightreservation.event.ReservationCancelledEvent;
import com.witkowski.flightreservation.event.ReservationCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationEmailListener {
    private final EmailService emailService;
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationCreated(ReservationCreatedEvent event) {
        try {
            emailService.sendReservationConfirmation(event);
        } catch (MailException ex) {
            log.error("Failed to send confirmation email for reservation {}", event.reservationNumber(), ex);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationCancelled(ReservationCancelledEvent event) {
        try {
            emailService.sendReservationCancellation(event);
        } catch (MailException ex) {
            log.error("Failed to send cancellation email for reservation {}", event.reservationNumber(), ex);
        }
    }
}