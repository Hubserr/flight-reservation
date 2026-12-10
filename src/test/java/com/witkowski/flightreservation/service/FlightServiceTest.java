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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlightServiceTest {

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private FlightService flightService;

    @BeforeEach
    void setUp() {
        flightService = new FlightService(flightRepository, new FlightMapper(), reservationRepository);
    }

    @Test
    void shouldReturnFlightWhenExists() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));

        FlightResponse response = flightService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.flightNumber()).isEqualTo("LO281");
        assertThat(response.departureAirport()).isEqualTo("Warszawa (WAW)");
        assertThat(response.arrivalAirport()).isEqualTo("Londyn (LHR)");
        assertThat(response.departed()).isFalse();
    }

    @Test
    void shouldThrowNotFoundWhenFlightDoesNotExist() {
        when(flightRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> flightService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldCreateFlight() {
        LocalDateTime departure = LocalDateTime.now().plusDays(15);
        LocalDateTime dayStart = departure.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO123", "Warszawa (WAW)", "Paryż (CDG)", departure, 140, false, 180
        );
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO123", dayStart, dayStart.plusDays(1))).thenReturn(false);
        when(flightRepository.save(any(Flight.class))).thenAnswer(invocation -> {
            Flight saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        FlightResponse response = flightService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.flightNumber()).isEqualTo("LO123");
        assertThat(response.seatCount()).isEqualTo(180);
        verify(flightRepository).save(any(Flight.class));
    }

    @Test
    void shouldRejectDuplicateFlightNumberOnSameDate() {
        LocalDateTime departure = LocalDateTime.now().plusDays(15);
        LocalDateTime dayStart = departure.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO123", "Warszawa (WAW)", "Paryż (CDG)", departure, 140, false, 180
        );
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO123", dayStart, dayStart.plusDays(1))).thenReturn(true);

        assertThatThrownBy(() -> flightService.create(request))
                .isInstanceOf(ConflictException.class);
        verify(flightRepository, never()).save(any());
    }

    @Test
    void shouldRejectSameDepartureAndArrivalAirport() {
        LocalDateTime departure = LocalDateTime.now().plusDays(15);
        LocalDateTime dayStart = departure.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO123", " Warszawa (WAW) ", "warszawa (waw)", departure, 140, false, 180
        );
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO123", dayStart, dayStart.plusDays(1))).thenReturn(false);

        assertThatThrownBy(() -> flightService.create(request))
                .isInstanceOf(BusinessValidationException.class);
        verify(flightRepository, never()).save(any());
    }

    @Test
    void shouldUpdateFlight() {
        Flight existing = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        LocalDateTime newDeparture = LocalDateTime.now().plusDays(20);
        LocalDateTime dayStart = newDeparture.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO999", "Kraków (KRK)", "Oslo (OSL)", newDeparture, 110, true, 160
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO999", dayStart, dayStart.plusDays(1))).thenReturn(false);
        when(reservationRepository.existsByFlightIdAndSeatNumberGreaterThan(1L, 160)).thenReturn(false);

        FlightResponse response = flightService.update(1L, request);

        assertThat(response.flightNumber()).isEqualTo("LO999");
        assertThat(response.departureAirport()).isEqualTo("Kraków (KRK)");
        assertThat(response.arrivalAirport()).isEqualTo("Oslo (OSL)");
        assertThat(response.roundTrip()).isTrue();
        assertThat(response.seatCount()).isEqualTo(160);
    }

    @Test
    void shouldAllowUpdateWithSameFlightNumberAndDate() {
        LocalDateTime departure = LocalDateTime.now().plusDays(10).withHour(8).withMinute(30);
        Flight existing = createFlight(1L, "LO281", departure);
        FlightRequest request = new FlightRequest(
                "LO281", "Warszawa (WAW)", "Berlin (BER)", departure.withHour(14), 90, false, 180
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));

        FlightResponse response = flightService.update(1L, request);

        assertThat(response.flightNumber()).isEqualTo("LO281");
        assertThat(response.arrivalAirport()).isEqualTo("Berlin (BER)");
        verify(flightRepository, never())
                .existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(any(), any(), any());
    }

    @Test
    void shouldRejectUpdateWhenNewFlightNumberAlreadyExistsOnTargetDate() {
        Flight existing = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        LocalDateTime newDeparture = LocalDateTime.now().plusDays(12);
        LocalDateTime dayStart = newDeparture.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO999", "Warszawa (WAW)", "Berlin (BER)", newDeparture, 90, false, 150
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO999", dayStart, dayStart.plusDays(1))).thenReturn(true);

        assertThatThrownBy(() -> flightService.update(1L, request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldRejectUpdateWhenSameFlightNumberAlreadyExistsOnNewDate() {
        Flight existing = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        LocalDateTime newDeparture = LocalDateTime.now().plusDays(11);
        LocalDateTime dayStart = newDeparture.toLocalDate().atStartOfDay();
        FlightRequest request = new FlightRequest(
                "LO281", "Warszawa (WAW)", "Londyn (LHR)", newDeparture, 150, false, 180
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(flightRepository.existsByFlightNumberAndDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(
                "LO281", dayStart, dayStart.plusDays(1))).thenReturn(true);

        assertThatThrownBy(() -> flightService.update(1L, request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldRejectReducingSeatCountBelowReservedSeats() {
        LocalDateTime departure = LocalDateTime.now().plusDays(10);
        Flight existing = createFlight(1L, "LO281", departure);
        FlightRequest request = new FlightRequest(
                "LO281", "Warszawa (WAW)", "Londyn (LHR)", departure, 150, false, 50
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByFlightIdAndSeatNumberGreaterThan(1L, 50)).thenReturn(true);

        assertThatThrownBy(() -> flightService.update(1L, request))
                .isInstanceOf(ConflictException.class);
        assertThat(existing.getSeatCount()).isEqualTo(180);
    }

    @Test
    void shouldNotCheckReservedSeatsWhenSeatCountNotReduced() {
        LocalDateTime departure = LocalDateTime.now().plusDays(10);
        Flight existing = createFlight(1L, "LO281", departure);
        FlightRequest request = new FlightRequest(
                "LO281", "Warszawa (WAW)", "Londyn (LHR)", departure, 150, false, 200
        );
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));

        FlightResponse response = flightService.update(1L, request);

        assertThat(response.seatCount()).isEqualTo(200);
        verify(reservationRepository, never()).existsByFlightIdAndSeatNumberGreaterThan(any(), anyInt());
    }

    @Test
    void shouldDeleteFlightWhenNoReservations() {
        Flight existing = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByFlightId(1L)).thenReturn(false);

        flightService.delete(1L);

        verify(flightRepository).deleteById(1L);
    }

    @Test
    void shouldRejectDeletingFlightWithReservations() {
        Flight existing = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByFlightId(1L)).thenReturn(true);

        assertThatThrownBy(() -> flightService.delete(1L))
                .isInstanceOf(ConflictException.class);
        verify(flightRepository, never()).deleteById(any());
    }

    private Flight createFlight(Long id, String flightNumber, LocalDateTime departureTime) {
        Flight flight = new Flight(flightNumber, "Warszawa (WAW)", "Londyn (LHR)", departureTime, 150, false, 180);
        ReflectionTestUtils.setField(flight, "id", id);
        return flight;
    }
}
