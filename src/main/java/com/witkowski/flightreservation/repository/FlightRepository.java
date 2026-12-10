package com.witkowski.flightreservation.repository;

import com.witkowski.flightreservation.model.Flight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface FlightRepository extends JpaRepository<Flight,Long> {
    boolean existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
            String flightNumber,
            LocalDateTime start,
            LocalDateTime end
    );
}
