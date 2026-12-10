package com.witkowski.flightreservation.service;

import com.witkowski.flightreservation.dto.PassengerRequest;
import com.witkowski.flightreservation.dto.PassengerResponse;
import com.witkowski.flightreservation.exception.ConflictException;
import com.witkowski.flightreservation.exception.ResourceNotFoundException;
import com.witkowski.flightreservation.mapper.PassengerMapper;
import com.witkowski.flightreservation.model.Passenger;
import com.witkowski.flightreservation.repository.PassengerRepository;
import com.witkowski.flightreservation.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PassengerServiceTest {

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private PassengerService passengerService;

    @BeforeEach
    void setUp() {
        passengerService = new PassengerService(passengerRepository, new PassengerMapper(), reservationRepository);
    }

    @Test
    void shouldReturnPassengerWhenExists() {
        Passenger passenger = createPassenger(1L, "jan.kowalski@example.com");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(passenger));

        PassengerResponse response = passengerService.getPassenger(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("Jan");
        assertThat(response.lastName()).isEqualTo("Kowalski");
        assertThat(response.email()).isEqualTo("jan.kowalski@example.com");
    }

    @Test
    void shouldThrowNotFoundWhenPassengerDoesNotExist() {
        when(passengerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passengerService.getPassenger(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldCreatePassengerWithNormalizedEmail() {
        PassengerRequest request = new PassengerRequest("Anna", "Nowak", "  Anna.Nowak@Example.COM ", "+48600300400");
        when(passengerRepository.existsByEmailIgnoreCase("anna.nowak@example.com")).thenReturn(false);
        when(passengerRepository.save(any(Passenger.class))).thenAnswer(invocation -> {
            Passenger saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 2L);
            return saved;
        });

        PassengerResponse response = passengerService.addPassenger(request);

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.firstName()).isEqualTo("Anna");
        assertThat(response.email()).isEqualTo("anna.nowak@example.com");
        verify(passengerRepository).save(any(Passenger.class));
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCaseOnCreate() {
        PassengerRequest request = new PassengerRequest("Jan", "Kowalski", "JAN.Kowalski@example.com", "+48600100200");
        when(passengerRepository.existsByEmailIgnoreCase("jan.kowalski@example.com")).thenReturn(true);

        assertThatThrownBy(() -> passengerService.addPassenger(request))
                .isInstanceOf(ConflictException.class);
        verify(passengerRepository, never()).save(any());
    }

    @Test
    void shouldUpdatePassenger() {
        Passenger existing = createPassenger(1L, "jan.kowalski@example.com");
        PassengerRequest request = new PassengerRequest("Janusz", "Kowalski", "  Janusz.Kowalski@Example.com ", "+48600999888");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(passengerRepository.existsByEmailIgnoreCase("janusz.kowalski@example.com")).thenReturn(false);

        PassengerResponse response = passengerService.updatePassenger(1L, request);

        assertThat(response.firstName()).isEqualTo("Janusz");
        assertThat(response.email()).isEqualTo("janusz.kowalski@example.com");
        assertThat(response.phone()).isEqualTo("+48600999888");
    }

    @Test
    void shouldAllowUpdateWithSameEmail() {
        Passenger existing = createPassenger(1L, "jan.kowalski@example.com");
        PassengerRequest request = new PassengerRequest("Jan", "Nowak", "JAN.KOWALSKI@example.com", "+48600999888");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));

        PassengerResponse response = passengerService.updatePassenger(1L, request);

        assertThat(response.lastName()).isEqualTo("Nowak");
        assertThat(response.email()).isEqualTo("jan.kowalski@example.com");
        verify(passengerRepository, never()).existsByEmailIgnoreCase(any());
    }

    @Test
    void shouldRejectUpdateWhenNewEmailAlreadyTaken() {
        Passenger existing = createPassenger(1L, "jan.kowalski@example.com");
        PassengerRequest request = new PassengerRequest("Jan", "Kowalski", "anna.nowak@example.com", "+48600100200");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(passengerRepository.existsByEmailIgnoreCase("anna.nowak@example.com")).thenReturn(true);

        assertThatThrownBy(() -> passengerService.updatePassenger(1L, request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldDeletePassengerWhenNoReservations() {
        Passenger existing = createPassenger(1L, "jan.kowalski@example.com");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByPassengerId(1L)).thenReturn(false);

        passengerService.deletePassenger(1L);

        verify(passengerRepository).deleteById(1L);
    }

    @Test
    void shouldRejectDeletingPassengerWithReservations() {
        Passenger existing = createPassenger(1L, "jan.kowalski@example.com");
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByPassengerId(1L)).thenReturn(true);

        assertThatThrownBy(() -> passengerService.deletePassenger(1L))
                .isInstanceOf(ConflictException.class);
        verify(passengerRepository, never()).deleteById(any());
    }

    private Passenger createPassenger(Long id, String email) {
        Passenger passenger = new Passenger("Jan", "Kowalski", email, "+48600100200");
        ReflectionTestUtils.setField(passenger, "id", id);
        return passenger;
    }
}
