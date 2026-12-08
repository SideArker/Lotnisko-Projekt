-- Run against the legacy database before importing into the Flyway schema.
SET SESSION time_zone = '+00:00';

SELECT 'passengers.email' AS duplicate_key, GROUP_CONCAT(passenger_id ORDER BY passenger_id) AS row_ids
FROM passengers
GROUP BY CONVERT(email USING utf8mb4) COLLATE utf8mb4_general_ci
HAVING COUNT(*) > 1;

SELECT 'certificates.name' AS duplicate_key, GROUP_CONCAT(certificate_id ORDER BY certificate_id) AS row_ids
FROM certificates
GROUP BY CONVERT(name USING utf8mb4) COLLATE utf8mb4_general_ci
HAVING COUNT(*) > 1;

SELECT 'flights.flight_number,departure_time' AS duplicate_key, GROUP_CONCAT(flight_id ORDER BY flight_id) AS row_ids
FROM flights
GROUP BY CONVERT(flight_number USING utf8mb4) COLLATE utf8mb4_general_ci, departure_time
HAVING COUNT(*) > 1;

SELECT 'tickets.flight_id,seat_number' AS duplicate_key, flight_id,
       CONVERT(seat_number USING utf8mb4) COLLATE utf8mb4_general_ci AS seat_key, COUNT(*) AS row_count
FROM tickets
GROUP BY flight_id, seat_key
HAVING COUNT(*) > 1;

SELECT 'tickets.flight_id,passenger_id' AS duplicate_key, flight_id, passenger_id, COUNT(*) AS row_count
FROM tickets
GROUP BY flight_id, passenger_id
HAVING COUNT(*) > 1;

SELECT 'airports.country_code' AS missing_reference, a.airport_id AS row_id
FROM airports a LEFT JOIN countries c ON c.country_code = a.country_code WHERE c.country_code IS NULL
UNION ALL
SELECT 'airlines.country_code', a.airline_id
FROM airlines a LEFT JOIN countries c ON c.country_code = a.country_code WHERE c.country_code IS NULL
UNION ALL
SELECT 'passengers.citizenship_country_code', p.passenger_id
FROM passengers p LEFT JOIN countries c ON c.country_code = p.citizenship_country_code WHERE c.country_code IS NULL
UNION ALL
SELECT 'aircraft.airline_id', a.aircraft_id
FROM aircraft a LEFT JOIN airlines l ON l.airline_id = a.airline_id WHERE l.airline_id IS NULL
UNION ALL
SELECT 'flights.aircraft_id', f.flight_id
FROM flights f LEFT JOIN aircraft a ON a.aircraft_id = f.aircraft_id WHERE a.aircraft_id IS NULL
UNION ALL
SELECT 'flights.origin_airport_id', f.flight_id
FROM flights f LEFT JOIN airports a ON a.airport_id = f.origin_airport_id WHERE a.airport_id IS NULL
UNION ALL
SELECT 'flights.destination_airport_id', f.flight_id
FROM flights f LEFT JOIN airports a ON a.airport_id = f.destination_airport_id WHERE a.airport_id IS NULL
UNION ALL
SELECT 'tickets.flight_id', t.flight_id
FROM tickets t LEFT JOIN flights f ON f.flight_id = t.flight_id WHERE f.flight_id IS NULL
UNION ALL
SELECT 'tickets.passenger_id', t.passenger_id
FROM tickets t LEFT JOIN passengers p ON p.passenger_id = t.passenger_id WHERE p.passenger_id IS NULL;

-- Terminals must satisfy V3 constraints before the legacy import.
SELECT terminal_id, name, terminal_type, status
FROM terminals
WHERE name IS NULL OR CHAR_LENGTH(TRIM(name)) = 0 OR CHAR_LENGTH(name) > 255
   OR terminal_type IS NULL OR CHAR_LENGTH(TRIM(terminal_type)) = 0 OR CHAR_LENGTH(terminal_type) > 20
   OR status IS NULL OR CHAR_LENGTH(TRIM(status)) = 0 OR CHAR_LENGTH(status) > 20;
