-- A cancelled ticket must not block its seat or the passenger's rebooking on the same flight.
-- The unique keys now use generated columns that are NULL for cancelled tickets
-- (a UNIQUE index allows many NULL values).
ALTER TABLE tickets
    ADD COLUMN active_seat_number VARCHAR(255)
        AS (IF(status = 'cancelled', NULL, seat_number)) PERSISTENT,
    ADD COLUMN active_passenger_id INT
        AS (IF(status = 'cancelled', NULL, passenger_id)) PERSISTENT,
    ADD CONSTRAINT uq_tickets_flight_active_seat UNIQUE (flight_id, active_seat_number),
    ADD CONSTRAINT uq_tickets_flight_active_passenger UNIQUE (flight_id, active_passenger_id);

-- Dropped separately, after the new keys exist, so the flight_id foreign key always has an index.
ALTER TABLE tickets
    DROP INDEX uq_tickets_flight_seat,
    DROP INDEX uq_tickets_flight_passenger;
