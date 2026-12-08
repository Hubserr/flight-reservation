package com.witkowski.flightreservation.model;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "passenger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Passenger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String email;
    private String phone;

    public Passenger(String firstName, String lastName, String email, String phone){
        this.firstName =firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
    }
    public void update(String firstName, String lastName, String email, String phone){
        this.firstName =firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
    }

}
