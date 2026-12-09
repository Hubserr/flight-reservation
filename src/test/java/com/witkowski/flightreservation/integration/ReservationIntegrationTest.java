package com.witkowski.flightreservation.integration;

import com.jayway.jsonpath.JsonPath;
import com.witkowski.flightreservation.TestcontainersConfiguration;
import com.witkowski.flightreservation.model.Flight;
import com.witkowski.flightreservation.repository.FlightRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FlightRepository flightRepository;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void shouldCreateUpdateAndCancelReservation() throws Exception {
        long flightId = createFlight("LO501", 180);
        long passengerId = createPassenger("Marek", "Zielinski", "marek.zielinski@example.com", "+48601100201");

        String reservationBody = """
                {
                    "flightId": %d,
                    "passengerId": %d,
                    "seatNumber": 12
                }
                """.formatted(flightId, passengerId);

        String responseJson = mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.reservationNumber").isNotEmpty())
                .andExpect(jsonPath("$.flightNumber").value("LO501"))
                .andExpect(jsonPath("$.seatNumber").value(12))
                .andExpect(jsonPath("$.passengerEmail").value("marek.zielinski@example.com"))
                .andExpect(jsonPath("$.departed").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String reservationNumber = JsonPath.read(responseJson, "$.reservationNumber");

        mockMvc.perform(get("/api/reservations/{reservationNumber}", reservationNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationNumber").value(reservationNumber))
                .andExpect(jsonPath("$.seatNumber").value(12));

        mockMvc.perform(patch("/api/reservations/{reservationNumber}", reservationNumber)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seatNumber": 25
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatNumber").value(25));

        mockMvc.perform(delete("/api/reservations/{reservationNumber}", reservationNumber))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/reservations/{reservationNumber}", reservationNumber))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnConflictWhenSeatAlreadyTaken() throws Exception {
        long flightId = createFlight("LO502", 180);
        long firstPassengerId = createPassenger("Adam", "Nowak", "adam.nowak@example.com", "+48601100202");
        long secondPassengerId = createPassenger("Ewa", "Kowalczyk", "ewa.kowalczyk@example.com", "+48601100203");

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "flightId": %d,
                                    "passengerId": %d,
                                    "seatNumber": 5
                                }
                                """.formatted(flightId, firstPassengerId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "flightId": %d,
                                    "passengerId": %d,
                                    "seatNumber": 5
                                }
                                """.formatted(flightId, secondPassengerId)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnBadRequestForInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/passengers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "firstName": "Piotr",
                                    "lastName": "Wisniewski",
                                    "email": "abc",
                                    "phone": "+48601100204"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void shouldReturnNotFoundForUnknownReservation() throws Exception {
        mockMvc.perform(get("/api/reservations/{reservationNumber}", "RES-NOEXIST"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectReservationForDepartedFlight() throws Exception {
        Flight departedFlight = flightRepository.save(new Flight(
                "LO503",
                "Warszawa (WAW)",
                "Berlin (BER)",
                LocalDateTime.now().minusDays(2).withNano(0),
                90,
                false,
                120
        ));
        long passengerId = createPassenger("Kasia", "Mazur", "kasia.mazur@example.com", "+48601100205");

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "flightId": %d,
                                    "passengerId": %d,
                                    "seatNumber": 10
                                }
                                """.formatted(departedFlight.getId(), passengerId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnConflictWhenDeletingFlightWithReservation() throws Exception {
        long flightId = createFlight("LO504", 150);
        long passengerId = createPassenger("Tomasz", "Lewandowski", "tomasz.lewandowski@example.com", "+48601100206");

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "flightId": %d,
                                    "passengerId": %d,
                                    "seatNumber": 1
                                }
                                """.formatted(flightId, passengerId)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/flights/{id}", flightId))
                .andExpect(status().isConflict());
    }

    private long createFlight(String flightNumber, int seatCount) throws Exception {
        String departureTime = LocalDateTime.now().plusDays(30).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String body = """
                {
                    "flightNumber": "%s",
                    "departureAirport": "Warszawa (WAW)",
                    "arrivalAirport": "Londyn (LHR)",
                    "departureTime": "%s",
                    "durationMinutes": 150,
                    "roundTrip": false,
                    "seatCount": %d
                }
                """.formatted(flightNumber, departureTime, seatCount);

        String responseJson = mockMvc.perform(post("/api/flights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return ((Number) JsonPath.read(responseJson, "$.id")).longValue();
    }

    private long createPassenger(String firstName, String lastName, String email, String phone) throws Exception {
        String body = """
                {
                    "firstName": "%s",
                    "lastName": "%s",
                    "email": "%s",
                    "phone": "%s"
                }
                """.formatted(firstName, lastName, email, phone);

        String responseJson = mockMvc.perform(post("/api/passengers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return ((Number) JsonPath.read(responseJson, "$.id")).longValue();
    }
}
