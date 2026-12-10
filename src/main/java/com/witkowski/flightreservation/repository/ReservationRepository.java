package com.witkowski.flightreservation.repository;

import com.witkowski.flightreservation.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation,Long> {

    Optional<Reservation> findByReservationNumber(String reservationNumber);
    boolean existsByReservationNumber(String reservationNumber);
    boolean existsByFlightIdAndSeatNumber(Long flightId, int seatNumber);
    boolean existsByFlightIdAndSeatNumberGreaterThan(Long flightId, int seatNumber);
    boolean existsByFlightId(Long flightId);
    boolean existsByPassengerId(Long passengerId);

}
