package com.witkowski.flightreservation.event;


import java.time.LocalDateTime;

public record ReservationCreatedEvent(
        String reservationNumber,
        String flightNumber,
        LocalDateTime departureTime,
        int seatNumber,
        String passengerEmail,
        String passengerFullName
) {
}
