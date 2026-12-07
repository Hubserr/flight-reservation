CREATE TABLE flight (
    id                BIGSERIAL PRIMARY KEY,
    flight_number     VARCHAR(6)   NOT NULL,
    departure_airport VARCHAR(100) NOT NULL,
    arrival_airport   VARCHAR(100) NOT NULL,
    departure_time    TIMESTAMP    NOT NULL,
    duration_minutes  INT          NOT NULL CHECK (duration_minutes > 0),
    round_trip        BOOLEAN      NOT NULL,
    seat_count        INT          NOT NULL CHECK (seat_count > 0),
    CONSTRAINT chk_flight_airports_differ CHECK (departure_airport <> arrival_airport)
);

CREATE UNIQUE INDEX uq_flight_number_per_day
    ON flight (flight_number, (departure_time::date));

CREATE TABLE passenger (
    id         BIGSERIAL PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    phone      VARCHAR(20)  NOT NULL
);

CREATE TABLE reservation (
    id                 BIGSERIAL PRIMARY KEY,
    reservation_number VARCHAR(20) NOT NULL UNIQUE,
    flight_id          BIGINT      NOT NULL REFERENCES flight (id),
    passenger_id       BIGINT      NOT NULL REFERENCES passenger (id),
    seat_number        INT         NOT NULL CHECK (seat_number > 0),
    created_at         TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT uq_reservation_flight_seat UNIQUE (flight_id, seat_number)
);