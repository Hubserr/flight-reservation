package com.witkowski.flightreservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationCreateRequest(
        @NotNull Long flightId,
        @NotNull Long passengerId,
        @NotNull @Positive Integer seatNumber
) {
}
