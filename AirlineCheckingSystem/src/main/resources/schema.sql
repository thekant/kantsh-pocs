-- Run this once against your PostgreSQL database (e.g. via psql or pgAdmin)
-- to set up the tables used by this POC.
--
--   createdb airline_db
--   psql -d airline_db -f schema.sql

CREATE TABLE IF NOT EXISTS flights (
    flight_id        SERIAL PRIMARY KEY,
    flight_number    VARCHAR(10) UNIQUE NOT NULL,
    origin           VARCHAR(50) NOT NULL,
    destination      VARCHAR(50) NOT NULL,
    total_seats      INT NOT NULL,
    available_seats  INT NOT NULL
);

CREATE TABLE IF NOT EXISTS bookings (
    booking_id       SERIAL PRIMARY KEY,
    flight_number    VARCHAR(10) NOT NULL REFERENCES flights(flight_number),
    passenger_name   VARCHAR(100) NOT NULL,
    passport_number  VARCHAR(20) NOT NULL,
    booking_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed data so the demo App has something to query/book
INSERT INTO flights (flight_number, origin, destination, total_seats, available_seats)
VALUES ('AI202', 'Bengaluru', 'Mumbai', 180, 180)
ON CONFLICT (flight_number) DO NOTHING;

INSERT INTO flights (flight_number, origin, destination, total_seats, available_seats)
VALUES ('AI505', 'Delhi', 'Chennai', 150, 150)
ON CONFLICT (flight_number) DO NOTHING;
