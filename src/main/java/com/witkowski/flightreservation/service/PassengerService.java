package com.witkowski.flightreservation.service;

import com.witkowski.flightreservation.dto.PassengerRequest;
import com.witkowski.flightreservation.dto.PassengerResponse;
import com.witkowski.flightreservation.exception.ConflictException;
import com.witkowski.flightreservation.exception.ResourceNotFoundException;
import com.witkowski.flightreservation.mapper.PassengerMapper;
import com.witkowski.flightreservation.model.Passenger;
import com.witkowski.flightreservation.repository.PassengerRepository;
import com.witkowski.flightreservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PassengerService {
    private final PassengerRepository passengerRepository;
    private final PassengerMapper passengerMapper;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public PassengerResponse getPassenger(Long id){
        return passengerMapper.toResponse(passengerRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("Passenger with " +id +" doesn't exist")));
    }

    @Transactional(readOnly = true)
    public Page<PassengerResponse> getAllPassengers(Pageable pageable){
        return passengerRepository.findAll(pageable).map(passengerMapper::toResponse);
    }

    @Transactional
    public PassengerResponse addPassenger(PassengerRequest request){
        if(passengerRepository.existsByEmail(request.email())){
            throw new ConflictException("Passenger already exists");
        }
        Passenger passenger = passengerMapper.toEntity(request);
        return passengerMapper.toResponse(passengerRepository.save(passenger));
    }
    @Transactional
    public PassengerResponse updatePassenger(Long id, PassengerRequest request){
        Passenger passenger = passengerRepository.findById(id).orElseThrow(()->
                new ResourceNotFoundException("Passenger with " +id +" doesn't exist"));

        if(!passenger.getEmail().equalsIgnoreCase(request.email().trim().toLowerCase())&&
                passengerRepository.existsByEmailIgnoreCase(request.email().trim().toLowerCase())){
                throw new ConflictException("This e-mail is already taken");
        }

        passenger.update(request.firstName(), request.lastName(), request.email(), request.phone());
        return passengerMapper.toResponse(passenger);
    }
    @Transactional
    public void deletePassenger(Long id){
        passengerRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Passenger with " +id +" doesn't exist"));
        if(reservationRepository.existsByPassengerId(id)){
            throw new ConflictException("Passenger "+id+" has reservation");
        }
        passengerRepository.deleteById(id);
    }
}
