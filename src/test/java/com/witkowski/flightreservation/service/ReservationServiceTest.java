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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private ReservationNumberGenerator numberGenerator;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(
                reservationRepository,
                flightRepository,
                passengerRepository,
                numberGenerator,
                new ReservationMapper(),
                eventPublisher
        );
    }

    @Test
    void shouldCreateReservationAndPublishEvent() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 2L, 12);

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(passengerRepository.findById(2L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 12)).thenReturn(false);
        when(numberGenerator.generate()).thenReturn("RES-ABC123");
        when(reservationRepository.existsByReservationNumber("RES-ABC123")).thenReturn(false);

        ReservationResponse response = reservationService.create(request);

        assertThat(response.reservationNumber()).isEqualTo("RES-ABC123");
        assertThat(response.flightNumber()).isEqualTo("LO281");
        assertThat(response.seatNumber()).isEqualTo(12);
        assertThat(response.passengerFirstName()).isEqualTo("Jan");
        assertThat(response.passengerLastName()).isEqualTo("Kowalski");
        assertThat(response.passengerEmail()).isEqualTo("jan.kowalski@example.com");
        assertThat(response.departed()).isFalse();

        verify(reservationRepository).saveAndFlush(any(Reservation.class));

        ArgumentCaptor<ReservationCreatedEvent> eventCaptor = ArgumentCaptor.forClass(ReservationCreatedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        ReservationCreatedEvent event = eventCaptor.getValue();
        assertThat(event.reservationNumber()).isEqualTo("RES-ABC123");
        assertThat(event.flightNumber()).isEqualTo("LO281");
        assertThat(event.seatNumber()).isEqualTo(12);
        assertThat(event.passengerEmail()).isEqualTo("jan.kowalski@example.com");
        assertThat(event.passengerFullName()).isEqualTo("Jan Kowalski");
    }

    @Test
    void shouldRetryNumberGenerationWhenCodeAlreadyExists() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 2L, 12);

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(passengerRepository.findById(2L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 12)).thenReturn(false);
        when(numberGenerator.generate()).thenReturn("RES-TAKEN1", "RES-FREE22");
        when(reservationRepository.existsByReservationNumber("RES-TAKEN1")).thenReturn(true);
        when(reservationRepository.existsByReservationNumber("RES-FREE22")).thenReturn(false);

        ReservationResponse response = reservationService.create(request);

        assertThat(response.reservationNumber()).isEqualTo("RES-FREE22");
        verify(numberGenerator, times(2)).generate();
    }

    @Test
    void shouldThrowNotFoundWhenFlightDoesNotExist() {
        ReservationCreateRequest request = new ReservationCreateRequest(99L, 2L, 12);
        when(flightRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldThrowNotFoundWhenPassengerDoesNotExist() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 99L, 12);
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(passengerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldRejectReservationForDepartedFlight() {
        Flight departedFlight = createFlight(1L, "LH1615", LocalDateTime.now().minusDays(1), 120);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 2L, 12);

        when(flightRepository.findById(1L)).thenReturn(Optional.of(departedFlight));
        when(passengerRepository.findById(2L)).thenReturn(Optional.of(passenger));

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessValidationException.class);
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldRejectSeatNumberExceedingSeatCount() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 100);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 2L, 101);

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(passengerRepository.findById(2L)).thenReturn(Optional.of(passenger));

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessValidationException.class);
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldRejectReservationWhenSeatAlreadyTaken() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        ReservationCreateRequest request = new ReservationCreateRequest(1L, 2L, 12);

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(passengerRepository.findById(2L)).thenReturn(Optional.of(passenger));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 12)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(ConflictException.class);
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldFindReservationByNumber() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.findByNumber("RES-ABC123");

        assertThat(response.reservationNumber()).isEqualTo("RES-ABC123");
        assertThat(response.seatNumber()).isEqualTo(15);
    }

    @Test
    void shouldThrowNotFoundWhenReservationDoesNotExist() {
        when(reservationRepository.findByReservationNumber("RES-NONE00")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.findByNumber("RES-NONE00"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldChangeSeat() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 20)).thenReturn(false);

        ReservationResponse response = reservationService.updateSeat("RES-ABC123", new ReservationUpdateRequest(20));

        assertThat(response.seatNumber()).isEqualTo(20);
        assertThat(reservation.getSeatNumber()).isEqualTo(20);
    }

    @Test
    void shouldAllowUpdatingToSameSeatWithoutConflictCheck() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.updateSeat("RES-ABC123", new ReservationUpdateRequest(15));

        assertThat(response.seatNumber()).isEqualTo(15);
        verify(reservationRepository, never()).existsByFlightIdAndSeatNumber(any(), anyInt());
    }

    @Test
    void shouldRejectSeatChangeWhenFlightAlreadyDeparted() {
        Flight departedFlight = createFlight(1L, "LH1615", LocalDateTime.now().minusDays(1), 120);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", departedFlight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.updateSeat("RES-ABC123", new ReservationUpdateRequest(20)))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldRejectSeatChangeWhenSeatExceedsSeatCount() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 100);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.updateSeat("RES-ABC123", new ReservationUpdateRequest(101)))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldRejectSeatChangeWhenSeatAlreadyTaken() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsByFlightIdAndSeatNumber(1L, 20)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.updateSeat("RES-ABC123", new ReservationUpdateRequest(20)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldCancelReservationAndPublishEvent() {
        Flight flight = createFlight(1L, "LO281", LocalDateTime.now().plusDays(10), 180);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", flight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        reservationService.cancel("RES-ABC123");

        verify(reservationRepository).delete(reservation);

        ArgumentCaptor<ReservationCancelledEvent> eventCaptor = ArgumentCaptor.forClass(ReservationCancelledEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        ReservationCancelledEvent event = eventCaptor.getValue();
        assertThat(event.reservationNumber()).isEqualTo("RES-ABC123");
        assertThat(event.flightNumber()).isEqualTo("LO281");
        assertThat(event.passengerEmail()).isEqualTo("jan.kowalski@example.com");
        assertThat(event.passengerFullName()).isEqualTo("Jan Kowalski");
    }

    @Test
    void shouldRejectCancellingDepartedFlightReservation() {
        Flight departedFlight = createFlight(1L, "LH1615", LocalDateTime.now().minusDays(1), 120);
        Passenger passenger = createPassenger(2L, "Jan", "Kowalski", "jan.kowalski@example.com");
        Reservation reservation = new Reservation("RES-ABC123", departedFlight, passenger, 15);
        when(reservationRepository.findByReservationNumber("RES-ABC123")).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel("RES-ABC123"))
                .isInstanceOf(BusinessValidationException.class);
        verify(reservationRepository, never()).delete(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    private Flight createFlight(Long id, String flightNumber, LocalDateTime departureTime, int seatCount) {
        Flight flight = new Flight(flightNumber, "Warszawa (WAW)", "Londyn (LHR)", departureTime, 150, false, seatCount);
        ReflectionTestUtils.setField(flight, "id", id);
        return flight;
    }

    private Passenger createPassenger(Long id, String firstName, String lastName, String email) {
        Passenger passenger = new Passenger(firstName, lastName, email, "+48600100200");
        ReflectionTestUtils.setField(passenger, "id", id);
        return passenger;
    }
}
