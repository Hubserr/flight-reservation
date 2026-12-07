INSERT INTO flight (flight_number, departure_airport, arrival_airport, departure_time, duration_minutes, round_trip, seat_count)
VALUES ('LO281',  'Warszawa (WAW)', 'Londyn (LHR)',     '2027-03-15 08:30:00', 150, false, 180),
       ('LO281',  'Warszawa (WAW)', 'Londyn (LHR)',     '2027-03-16 08:30:00', 150, false, 180),
       ('FR1234', 'Kraków (KRK)',   'Paryż (BVA)',      '2027-04-02 14:10:00', 135, true,  189),
       ('W61305', 'Gdańsk (GDN)',   'Oslo (TRF)',       '2027-05-20 06:45:00', 90,  false, 186),
       ('LH1615', 'Wrocław (WRO)',  'Frankfurt (FRA)',  '2026-01-10 07:00:00', 85,  false, 120);

INSERT INTO passenger (first_name, last_name, email, phone)
VALUES ('Jan',  'Kowalski', 'jan.kowalski@example.com', '+48600100200'),
       ('Anna', 'Nowak',    'anna.nowak@example.com',   '+48600300400');