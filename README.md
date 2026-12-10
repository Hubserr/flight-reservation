# Flight Reservation System

REST API for managing flights, passengers, and flight reservations built with Java 25 and Spring Boot.

## Tech Stack

- **Java 25**, **Spring Boot 4.2** (Web MVC, Data JPA, Validation, Mail)
- **PostgreSQL 17** with **Flyway** schema migrations and seed data
- **Mailpit** for local SMTP email testing
- **Springdoc OpenAPI / Swagger UI** for interactive API documentation
- **Static Web UI** (HTML/CSS/JS served directly by Spring Boot)
- **JUnit 5**, **Mockito**, **MockMvc**, and **Testcontainers** for unit and integration tests
- **Docker Compose** (integrated via `spring-boot-docker-compose`)

## Prerequisites

- **JDK 25** (or newer)
- **Docker** (running locally for PostgreSQL, Mailpit, and Testcontainers)

## Getting Started

1. Clone the repository and enter the project directory:

```bash
git clone https://github.com/Hubserr/flight-reservation.git
cd flight-reservation
```

2. Run the application:

Linux / macOS:
```bash
./mvnw spring-boot:run
```

Windows (PowerShell):
```powershell
.\mvnw.cmd spring-boot:run
```

Spring Boot Docker Compose integration automatically starts **PostgreSQL** (`localhost:5432`) and **Mailpit** (`localhost:1025` SMTP, `localhost:8025` Web UI) from `compose.yaml`. Flyway applies the database schema (`V1__init.sql`) and loads sample flights and passengers (`V2__sample_data.sql`) on startup.

> You can also start the infrastructure manually beforehand with `docker compose up -d`.

### Useful Local URLs

- **Web UI:** `http://localhost:8080`
- **API base URL:** `http://localhost:8080/api`
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Mailpit Web UI (sent emails):** `http://localhost:8025`

## Running Tests

Run all unit and integration tests (requires Docker for Testcontainers):

Linux / macOS:
```bash
./mvnw test
```

Windows (PowerShell):
```powershell
.\mvnw.cmd test
```

Run unit tests only (no Docker required):

```bash
./mvnw test -Dtest="FlightServiceTest,PassengerServiceTest,ReservationServiceTest,EmailServiceTest"
```

## API Overview

All collection endpoints support Spring Data pagination and sorting query parameters (`page`, `size`, `sort`).

### Flights (`/api/flights`)

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/flights` | List flights (paginated) |
| `GET` | `/api/flights/{id}` | Get flight details |
| `POST` | `/api/flights` | Create a new flight |
| `PUT` | `/api/flights/{id}` | Update an existing flight |
| `DELETE` | `/api/flights/{id}` | Delete a flight (blocked if reservations exist) |

Example request (`POST /api/flights`):
```bash
curl -X POST http://localhost:8080/api/flights \
  -H "Content-Type: application/json" \
  -d '{
    "flightNumber": "LO381",
    "departureAirport": "Warszawa (WAW)",
    "arrivalAirport": "Mediolan (MXP)",
    "departureTime": "2027-06-15T10:30:00",
    "durationMinutes": 130,
    "roundTrip": true,
    "seatCount": 180
  }'
```

### Passengers (`/api/passengers`)

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/passengers` | List passengers (paginated) |
| `GET` | `/api/passengers/{id}` | Get passenger details |
| `POST` | `/api/passengers` | Create a new passenger |
| `PUT` | `/api/passengers/{id}` | Update passenger details |
| `DELETE` | `/api/passengers/{id}` | Delete a passenger (blocked if reservations exist) |

Example request (`POST /api/passengers`):
```bash
curl -X POST http://localhost:8080/api/passengers \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Katarzyna",
    "lastName": "Wiśniewska",
    "email": "katarzyna.wisniewska@example.com",
    "phone": "+48600500600"
  }'
```

### Reservations (`/api/reservations`)

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/reservations` | List reservations (paginated) |
| `GET` | `/api/reservations/{reservationNumber}` | Get reservation by its code (e.g. `RES-A7K2M9`) |
| `POST` | `/api/reservations` | Create a reservation and send confirmation email |
| `PATCH` | `/api/reservations/{reservationNumber}` | Change reserved seat number |
| `DELETE` | `/api/reservations/{reservationNumber}` | Cancel a reservation and send cancellation email |

Example request (`POST /api/reservations`):
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{
    "flightId": 1,
    "passengerId": 1,
    "seatNumber": 15
  }'
```

Example seat change (`PATCH /api/reservations/RES-A7K2M9`):
```bash
curl -X PATCH http://localhost:8080/api/reservations/RES-A7K2M9 \
  -H "Content-Type: application/json" \
  -d '{
    "seatNumber": 24
  }'
```

## Key Features & Design Decisions

- **Seat model (`seatCount` vs `seatNumber`):** Instead of storing a single reserved seat on `Flight`, `Flight` defines the plane capacity (`seatCount`) while `Reservation` stores the assigned `seatNumber`. This supports multiple reservations per flight and enforces uniqueness at both the service layer and database level (`uq_reservation_flight_seat`).
- **Flight uniqueness per day:** A flight number can repeat on different dates (matching real-world airline schedules, e.g. `LO281` in the sample data), while duplicate `(flight_number, departure_time::date)` entries are prevented.
- **Dynamic `departed` status:** Rather than persisting a mutable flag, `departed` is computed from `departureTime` against the current time. Creating, modifying, or cancelling reservations for departed flights is rejected.
- **Seat count guard:** Updating a flight cannot lower `seatCount` below any already reserved seat number.
- **Email notifications:** Confirmation and cancellation emails (containing reservation number, flight number, and departure date/time) are sent asynchronously after transaction commit (`@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async`), so SMTP failures never roll back a committed reservation.
- **Validation & error handling:** All incoming payloads are validated with Jakarta Bean Validation (`@NotBlank`, `@Email`, `@Pattern`, `@Future`, `@Positive`). Errors return RFC 7807 `ProblemDetail` JSON responses (`400 Bad Request`, `404 Not Found`, `409 Conflict`).
- **Email normalization:** Passenger email addresses are trimmed, lowercased, and checked for uniqueness case-insensitively.

## Sample Seed Data

On first startup, Flyway seeds:
- **7 flights** (`LO281` on two dates, `FR1234`, `W61305`, `LO381`, `KL1362` in the future, and `LH1615` in the past to test departed flight handling)
- **5 passengers** (`Jan Kowalski`, `Anna Nowak`, `Piotr Wiśniewski`, `Zofia Kamińska`, `Michał Wójcik`)
- **5 reservations** (4 upcoming bookings and 1 on the departed `LH1615` flight)
