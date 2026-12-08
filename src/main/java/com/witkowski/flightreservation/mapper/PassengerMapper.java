package com.witkowski.flightreservation.mapper;

import com.witkowski.flightreservation.dto.PassengerRequest;
import com.witkowski.flightreservation.dto.PassengerResponse;
import com.witkowski.flightreservation.model.Passenger;
import org.springframework.stereotype.Component;

@Component
public class PassengerMapper {
    public Passenger toEntity(PassengerRequest request){
        return new Passenger(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone());
    }
    public PassengerResponse toResponse(Passenger passenger){
        return new PassengerResponse(
                passenger.getId(),
                passenger.getFirstName(),
                passenger.getLastName(),
                passenger.getEmail(),
                passenger.getPhone());
    }
}
