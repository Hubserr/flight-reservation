package com.witkowski.flightreservation.service;

import com.witkowski.flightreservation.dto.ReservationCreateRequest;
import com.witkowski.flightreservation.dto.ReservationResponse;
import com.witkowski.flightreservation.dto.ReservationUpdateRequest;
import com.witkowski.flightreservation.event.ReservationCancelledEvent;
import com.witkowski.flightreservation.event.ReservationCreatedEvent;
import com.witkowski.flightreservation.exception.BusinessValidationException;
import com.witkowski.flightreservation.exception.ConflictException;
import com.witkowski.flightreservation.exception.ResourceNotFoundException;
import com.witkowski.flightreservation.mapper.ReservationMapper;
import com.witkowski.flightreservation.model.Flight;
import com.witkowski.flightreservation.model.Passenger;
import com.witkowski.flightreservation.model.Reservation;
import com.witkowski.flightreservation.repository.FlightRepository;
import com.witkowski.flightreservation.repository.PassengerRepository;
import com.witkowski.flightreservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final ReservationNumberGenerator numberGenerator;
    private final ReservationMapper reservationMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ReservationResponse create(ReservationCreateRequest request){
        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(()->new ResourceNotFoundException("Flight with id "+request.flightId()+" doesn't exist"));
        Passenger passenger = passengerRepository.findById(request.passengerId())
                .orElseThrow(()->new ResourceNotFoundException("Passenger with id "+request.passengerId()+" doesn't exist"));

        if(flight.hasDeparted(LocalDateTime.now())){
            throw new BusinessValidationException("Flight has already taken place");
        }
        if(request.seatNumber()>flight.getSeatCount()){
            throw new BusinessValidationException("This seat is not available on this plane");
        }
        if(reservationRepository.existsByFlightIdAndSeatNumber(request.flightId(), request.seatNumber())){
            throw new ConflictException("This seat is already taken");
        }
        String reservationNumber = generateUniqueReservationNumber();
        Reservation reservation = new Reservation(reservationNumber,flight,passenger,request.seatNumber());
        reservationRepository.saveAndFlush(reservation);

        eventPublisher.publishEvent(new ReservationCreatedEvent(
                reservation.getReservationNumber(),
                flight.getFlightNumber(),
                flight.getDepartureTime(),
                reservation.getSeatNumber(),
                passenger.getEmail(),
                passenger.getFirstName() + " " + passenger.getLastName()
        ));

        return reservationMapper.toResponse(reservation);

    }

    @Transactional(readOnly = true)
    public ReservationResponse findByNumber(String number){
        return reservationMapper.toResponse(reservationRepository.findByReservationNumber(number)
                .orElseThrow(()-> new ResourceNotFoundException("Reservation with number "+number+" doesn't exist")));
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> findAll(Pageable pageable){
        return reservationRepository.findAll(pageable).map(reservation -> reservationMapper.toResponse(reservation));
    }

    @Transactional
    public ReservationResponse updateSeat(String number,ReservationUpdateRequest request){
        Reservation reservation = reservationRepository.findByReservationNumber(number)
                .orElseThrow(()-> new ResourceNotFoundException("Reservation with number "+number+" doesn't exist"));
        Flight flight = reservation.getFlight();
        int newSeat = request.seatNumber();

        if(flight.hasDeparted(LocalDateTime.now())){
            throw new BusinessValidationException("Flight "+ flight.getFlightNumber()+" has already taken place");
        }
        if(request.seatNumber()>flight.getSeatCount()){
            throw new BusinessValidationException("Seat number " + newSeat+ " exceeds flight seat count (" + flight.getSeatCount() + ")");
        }
        if(newSeat!=reservation.getSeatNumber() && reservationRepository.existsByFlightIdAndSeatNumber(flight.getId(),newSeat)){
            throw new ConflictException("This seat is already taken");
        }
        reservation.setSeatNumber(newSeat);
        return reservationMapper.toResponse(reservation);
    }
    @Transactional
    public void cancel(String reservationNumber){

        Reservation reservation = reservationRepository.findByReservationNumber(reservationNumber)
                .orElseThrow(()-> new ResourceNotFoundException("Reservation " + reservationNumber+" doesn't exist"));
        if (reservation.getFlight().hasDeparted(LocalDateTime.now())){
            throw new BusinessValidationException("Cannot cancel reservation for a flight that already has departed");
        }

        Flight flight = reservation.getFlight();
        Passenger passenger = reservation.getPassenger();

        reservationRepository.delete(reservation);

        eventPublisher.publishEvent(new ReservationCancelledEvent(
                reservation.getReservationNumber(),
                flight.getFlightNumber(),
                flight.getDepartureTime(),
                passenger.getEmail(),
                passenger.getFirstName() + " " + passenger.getLastName()
        ));    }



    private String generateUniqueReservationNumber(){
        String code;
        do {
            code = numberGenerator.generate();
        } while (reservationRepository.existsByReservationNumber(code));

        return code;

    }

}
