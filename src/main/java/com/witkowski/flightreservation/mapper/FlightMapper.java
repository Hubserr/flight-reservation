package com.witkowski.flightreservation.mapper;

import com.witkowski.flightreservation.dto.FlightRequest;
import com.witkowski.flightreservation.dto.FlightResponse;
import com.witkowski.flightreservation.model.Flight;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class FlightMapper {

    public Flight toEntity(FlightRequest request){
    return new Flight(request.flightNumber(),
            request.departureAirport(),
            request.arrivalAirport(),
            request.departureTime(),
            request.durationMinutes(),
            request.roundTrip(),
            request.seatCount()
        );
    }

    public FlightResponse toResponse(Flight flight){
        return new FlightResponse(
                flight.getId(),
                flight.getFlightNumber(),
                flight.getDepartureAirport(),
                flight.getArrivalAirport(),
                flight.getDepartureTime(),
                flight.getDurationMinutes(),
                flight.isRoundTrip(),
                flight.getSeatCount(),
                flight.hasDeparted(LocalDateTime.now())
        );
    }

}
