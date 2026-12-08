package com.witkowski.flightreservation.model;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name= "flight")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String flightNumber;
    private String departureAirport;
    private String arrivalAirport;
    private LocalDateTime departureTime;
    private int durationMinutes;
    private boolean roundTrip;
    private int seatCount;
    public boolean hasDeparted(LocalDateTime now) {
        return departureTime.isBefore(now);
    }

    public Flight(String flightNumber, String departureAirport, String arrivalAirport,
                  LocalDateTime departureTime, int durationMinutes, boolean roundTrip, int seatCount){
        this.flightNumber = flightNumber;
        this.departureAirport = departureAirport;
        this.arrivalAirport = arrivalAirport;
        this.departureTime = departureTime;
        this.durationMinutes = durationMinutes;
        this.roundTrip = roundTrip;
        this.seatCount = seatCount;
    }
    public void update (String flightNumber, String departureAirport, String arrivalAirport,
                  LocalDateTime departureTime, int durationMinutes, boolean roundTrip, int seatCount){
        this.flightNumber = flightNumber;
        this.departureAirport = departureAirport;
        this.arrivalAirport = arrivalAirport;
        this.departureTime = departureTime;
        this.durationMinutes = durationMinutes;
        this.roundTrip = roundTrip;
        this.seatCount = seatCount;
    }

}
