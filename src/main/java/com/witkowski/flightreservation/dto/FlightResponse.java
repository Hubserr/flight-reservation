package com.witkowski.flightreservation.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record FlightResponse(
        @NotBlank Long id,
        @NotBlank @Pattern(regexp = "^[A-Z0-9]{2}\\d{1,4}$") String flightNumber,
        @NotBlank @Size(max = 100) String departureAirport,
        @NotBlank @Size(max = 100) String arrivalAirport,
        @NotNull @Future LocalDateTime departureTime,
        @NotNull @Positive Integer durationMinutes,
        @NotNull Boolean roundTrip,
        @NotNull @Positive Integer seatCount,
        @NotNull Boolean departed
) {}
