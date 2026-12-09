package com.witkowski.flightreservation.dto;

import java.time.LocalDateTime;

public record FlightResponse(
        Long id,
        String flightNumber,
        String departureAirport,
        String arrivalAirport,
        LocalDateTime departureTime,
        Integer durationMinutes,
        Boolean roundTrip,
        Integer seatCount,
        Boolean departed
) {}
