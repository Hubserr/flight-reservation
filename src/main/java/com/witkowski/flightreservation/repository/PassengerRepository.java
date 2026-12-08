package com.witkowski.flightreservation.repository;

import com.witkowski.flightreservation.model.Passenger;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerRepository extends JpaRepository<Passenger,Long> {

    boolean existsByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
}
