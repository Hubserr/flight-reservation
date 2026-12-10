package com.witkowski.flightreservation.repository;

import com.witkowski.flightreservation.model.Passenger;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerRepository extends JpaRepository<Passenger,Long> {

    boolean existsByEmailIgnoreCase(String email);
}
