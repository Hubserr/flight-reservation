package com.witkowski.flightreservation.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record ReservationResponse(
        String reservationNumber,
        String flightNumber,
        LocalDateTime departureTime,
        Integer seatNumber,
        String passengerFirstName,
        String passengerLastName,
        String passengerEmail,
        String passengerPhone,
        Boolean departed
) {
}
