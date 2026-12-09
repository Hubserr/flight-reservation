package com.witkowski.flightreservation.event;

import java.time.LocalDateTime;

public record ReservationCancelledEvent(
        String reservationNumber,
        String flightNumber,
        LocalDateTime departureTime,
        String passengerEmail,
        String passengerFullName
) {
}
