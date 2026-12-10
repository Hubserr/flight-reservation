package com.witkowski.flightreservation.service;

import com.witkowski.flightreservation.dto.FlightRequest;
import com.witkowski.flightreservation.dto.FlightResponse;
import com.witkowski.flightreservation.exception.BusinessValidationException;
import com.witkowski.flightreservation.exception.ConflictException;
import com.witkowski.flightreservation.exception.ResourceNotFoundException;
import com.witkowski.flightreservation.mapper.FlightMapper;
import com.witkowski.flightreservation.model.Flight;
import com.witkowski.flightreservation.repository.FlightRepository;
import com.witkowski.flightreservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;


@Service
@RequiredArgsConstructor
public class FlightService {

    private final FlightRepository flightRepository;
    private final FlightMapper flightMapper;
    private final ReservationRepository reservationRepository;


    @Transactional(readOnly = true)
    public Page<FlightResponse> findAll(Pageable pageable){
        return flightRepository.findAll(pageable).map(flightMapper::toResponse);
    }
    @Transactional(readOnly = true)
    public FlightResponse findById(Long id){
        return flightMapper.toResponse(flightRepository.findById(id).
                orElseThrow(()->new ResourceNotFoundException("Flight with id: "+id+" doesn't exist")));
    }

    @Transactional
    public FlightResponse create(FlightRequest request){

        if(existsOnSameDate(request.flightNumber(), request.departureTime())){
            throw new ConflictException("Flight already exists on this date");
        }
        if(request.arrivalAirport().trim().equalsIgnoreCase(request.departureAirport().trim())){
            throw new BusinessValidationException("Arrival and Departure Airports cannot be the same");
        }
        Flight flight = flightMapper.toEntity(request);
        return flightMapper.toResponse(flightRepository.save(flight));
    }
    @Transactional
    public FlightResponse update(Long id,FlightRequest request){
        Flight flight = flightRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Flight with id: "+id+" doesn't exist"));
        boolean sameFlightSlot = request.flightNumber().equals(flight.getFlightNumber())
                && request.departureTime().toLocalDate().equals(flight.getDepartureTime().toLocalDate());
        if(!sameFlightSlot && existsOnSameDate(request.flightNumber(), request.departureTime())){
                throw new ConflictException("Flight already exists on this date");
        }

        if(request.arrivalAirport().trim().equalsIgnoreCase(request.departureAirport().trim())){
            throw new BusinessValidationException("Arrival and Departure Airports cannot be the same");
        }
        if(request.seatCount() < flight.getSeatCount()
                && reservationRepository.existsByFlightIdAndSeatNumberGreaterThan(id, request.seatCount())){
            throw new ConflictException("Cannot reduce seat count below already reserved seats");
        }
        flight.update(request.flightNumber(),request.departureAirport(), request.arrivalAirport(),
                request.departureTime(), request.durationMinutes(), request.roundTrip(), request.seatCount());
        return flightMapper.toResponse(flight);

    }


    @Transactional
    public void delete(Long id){
        flightRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Flight with id: "+id+" doesn't exist"));
        if(reservationRepository.existsByFlightId(id)){
            throw new ConflictException("Flight "+ id+" has reservation");
        }
        flightRepository.deleteById(id);
    }

    private boolean existsOnSameDate(String flightNumber, LocalDateTime departureTime){
        LocalDateTime dayStart = departureTime.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        return flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                flightNumber, dayStart, dayEnd
        );
    }
}
