package com.witkowski.flightreservation.model;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="flight_id")
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="passenger_id")
    private Passenger passenger;


    private String reservationNumber;
    private int seatNumber;
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate(){createdAt = LocalDateTime.now();}

    public Reservation(String reservationNumber, Flight flight,Passenger passenger, int seatNumber){
        this.reservationNumber = reservationNumber;
        this.flight = flight;
        this.passenger = passenger;
        this.seatNumber = seatNumber;
    }
}
