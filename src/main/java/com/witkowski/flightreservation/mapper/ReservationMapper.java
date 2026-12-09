package com.witkowski.flightreservation.mapper;

import com.witkowski.flightreservation.dto.ReservationResponse;
import com.witkowski.flightreservation.model.Flight;
import com.witkowski.flightreservation.model.Passenger;
import com.witkowski.flightreservation.model.Reservation;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ReservationMapper {

    public ReservationResponse toResponse(Reservation reservation) {
        Flight flight = reservation.getFlight();
        Passenger passenger = reservation.getPassenger();

        return new ReservationResponse(
                reservation.getReservationNumber(),
                flight.getFlightNumber(),
                flight.getDepartureTime(),
                reservation.getSeatNumber(),
                passenger.getFirstName(),
                passenger.getLastName(),
                passenger.getEmail(),
                passenger.getPhone(),
                flight.hasDeparted(LocalDateTime.now())
        );
    }
}