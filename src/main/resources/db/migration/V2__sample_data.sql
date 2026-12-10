INSERT INTO flight (flight_number, departure_airport, arrival_airport, departure_time, duration_minutes, round_trip, seat_count)
VALUES ('LO281',  'Warszawa (WAW)', 'Londyn (LHR)',     '2027-03-15 08:30:00', 150, false, 180),
       ('LO281',  'Warszawa (WAW)', 'Londyn (LHR)',     '2027-03-16 08:30:00', 150, false, 180),
       ('FR1234', 'Kraków (KRK)',   'Paryż (BVA)',      '2027-04-02 14:10:00', 135, true,  189),
       ('W61305', 'Gdańsk (GDN)',   'Oslo (TRF)',       '2027-05-20 06:45:00', 90,  false, 186),
       ('LO381',  'Warszawa (WAW)', 'Mediolan (MXP)',   '2027-06-10 11:20:00', 130, true,  150),
       ('KL1362', 'Poznań (POZ)',   'Amsterdam (AMS)',  '2027-07-04 09:15:00', 105, true,  132),
       ('LH1615', 'Wrocław (WRO)',  'Frankfurt (FRA)',  '2026-01-10 07:00:00', 85,  false, 120);

INSERT INTO passenger (first_name, last_name, email, phone)
VALUES ('Jan',    'Kowalski',   'jan.kowalski@example.com',     '+48600100200'),
       ('Anna',   'Nowak',      'anna.nowak@example.com',       '+48600300400'),
       ('Piotr',  'Wiśniewski', 'piotr.wisniewski@example.com', '+48600500600'),
       ('Zofia',  'Kamińska',   'zofia.kaminska@example.com',   '+48600700800'),
       ('Michał', 'Wójcik',     'michal.wojcik@example.com',    '+48600900100');

INSERT INTO reservation (reservation_number, flight_id, passenger_id, seat_number)
VALUES ('RES-A7K2M9',
        (SELECT id FROM flight WHERE flight_number = 'LO281' AND departure_time = '2027-03-15 08:30:00'),
        (SELECT id FROM passenger WHERE email = 'jan.kowalski@example.com'),
        12),
       ('RES-B4N8P3',
        (SELECT id FROM flight WHERE flight_number = 'LO281' AND departure_time = '2027-03-15 08:30:00'),
        (SELECT id FROM passenger WHERE email = 'anna.nowak@example.com'),
        13),
       ('RES-C9T5W2',
        (SELECT id FROM flight WHERE flight_number = 'FR1234' AND departure_time = '2027-04-02 14:10:00'),
        (SELECT id FROM passenger WHERE email = 'piotr.wisniewski@example.com'),
        5),
       ('RES-D6X3Y7',
        (SELECT id FROM flight WHERE flight_number = 'LO381' AND departure_time = '2027-06-10 11:20:00'),
        (SELECT id FROM passenger WHERE email = 'zofia.kaminska@example.com'),
        24),
       ('RES-E2H9V4',
        (SELECT id FROM flight WHERE flight_number = 'LH1615' AND departure_time = '2026-01-10 07:00:00'),
        (SELECT id FROM passenger WHERE email = 'michal.wojcik@example.com'),
        8);
