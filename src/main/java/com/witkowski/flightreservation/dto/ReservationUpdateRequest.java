package com.witkowski.flightreservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationUpdateRequest (
        @NotNull @Positive Integer seatNumber
){
}
