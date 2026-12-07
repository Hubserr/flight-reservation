package com.witkowski.flightreservation;

import org.springframework.boot.SpringApplication;

public class TestFlightReservationApplication {

	public static void main(String[] args) {
		SpringApplication.from(FlightReservationApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
