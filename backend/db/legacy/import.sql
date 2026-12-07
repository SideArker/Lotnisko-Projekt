-- Read from lotnisko_legacy and write into the selected Flyway database.
-- Run in batch mode. Set @apply_legacy_import = 1 in the session to commit.
SET SESSION time_zone = '+00:00';
SET SESSION sql_mode = 'STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO,NO_ENGINE_SUBSTITUTION';
SET SESSION foreign_key_checks = 1, check_constraint_checks = 1, unique_checks = 1;

DELIMITER //
BEGIN NOT ATOMIC
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    IF DATABASE() IS NULL OR DATABASE() = 'lotnisko_legacy' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Select a separate Flyway destination database';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM flyway_schema_history WHERE version = '2' AND success = 1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Apply Flyway migrations to the destination first';
    END IF;

    START TRANSACTION;

    IF EXISTS (
        SELECT 1 FROM airlines UNION ALL SELECT 1 FROM airports UNION ALL SELECT 1 FROM aircraft
        UNION ALL SELECT 1 FROM passengers UNION ALL SELECT 1 FROM terminals UNION ALL SELECT 1 FROM gates
        UNION ALL SELECT 1 FROM flights UNION ALL SELECT 1 FROM tickets UNION ALL SELECT 1 FROM baggage
        UNION ALL SELECT 1 FROM employees UNION ALL SELECT 1 FROM certificates UNION ALL SELECT 1 FROM employee_certificates
        UNION ALL SELECT 1 FROM flight_crew UNION ALL SELECT 1 FROM lounges UNION ALL SELECT 1 FROM lounge_access
        UNION ALL SELECT 1 FROM lounge_visits UNION ALL SELECT 1 FROM loyalty_program
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The destination already contains application data';
    END IF;

    INSERT INTO countries (country_code, name, phone_prefix)
    SELECT country_code, name, phone_prefix FROM lotnisko_legacy.countries
    ON DUPLICATE KEY UPDATE name = VALUES(name), phone_prefix = VALUES(phone_prefix);

    INSERT INTO airlines (airline_id, iata_code, icao_code, name, emergency_phone_number, country_code)
    SELECT airline_id, iata_code, icao_code, name, emergency_phone_number, country_code FROM lotnisko_legacy.airlines;

    INSERT INTO airports (airport_id, iata_code, icao_code, name, city, country_code)
    SELECT airport_id, iata_code, icao_code, name, city, country_code FROM lotnisko_legacy.airports;

    INSERT INTO aircraft (aircraft_id, airline_id, model, registration, seats)
    SELECT aircraft_id, airline_id, model, registration, seats FROM lotnisko_legacy.aircraft;

    INSERT INTO passengers (passenger_id, first_name, last_name, phone_number, email, citizenship_country_code)
    SELECT passenger_id, first_name, last_name, phone_number, email, citizenship_country_code
    FROM lotnisko_legacy.passengers;

    INSERT INTO terminals (terminal_id, name, terminal_type, status)
    SELECT terminal_id, name, terminal_type, status FROM lotnisko_legacy.terminals;

    INSERT INTO gates (gate_id, terminal_id, name, status)
    SELECT gate_id, terminal_id, name, status FROM lotnisko_legacy.gates;

    INSERT INTO flights (
        flight_id, aircraft_id, flight_number, origin_airport_id, destination_airport_id, departure_time, arrival_time,
        actual_departure_time, actual_arrival_time, status, gate_id
    )
    SELECT flight_id, aircraft_id, flight_number, origin_airport_id, destination_airport_id, departure_time, arrival_time,
           actual_departure_time, actual_arrival_time, status, gate_id
    FROM lotnisko_legacy.flights;

    INSERT INTO tickets (ticket_id, passenger_id, flight_id, seat_number, travel_class, price, purchase_date, status)
    SELECT CAST(ticket_id AS UUID), passenger_id, flight_id, seat_number, travel_class, price, purchase_date, status
    FROM lotnisko_legacy.tickets;

    INSERT INTO baggage (baggage_id, ticket_id, tag_number, weight_kg, baggage_type, status)
    SELECT baggage_id, CAST(ticket_id AS UUID), tag_number, weight_kg, baggage_type, status FROM lotnisko_legacy.baggage;

    INSERT INTO employees (employee_id, airline_id, first_name, last_name, position, phone_number, email, date_of_birth, date_of_employment)
    SELECT employee_id, airline_id, first_name, last_name, position, phone_number, email, date_of_birth, date_of_employment
    FROM lotnisko_legacy.employees;

    INSERT INTO certificates (certificate_id, name)
    SELECT certificate_id, name FROM lotnisko_legacy.certificates;

    INSERT INTO employee_certificates (employee_certificate_id, employee_id, certificate_id, issue_date, expiry_date)
    SELECT employee_certificate_id, employee_id, certificate_id, issue_date, expiry_date
    FROM lotnisko_legacy.employee_certificates;

    INSERT INTO flight_crew (flight_crew_id, flight_id, employee_id, role, duty_start, duty_end, status)
    SELECT flight_crew_id, flight_id, employee_id, role, duty_start, duty_end, status FROM lotnisko_legacy.flight_crew;

    INSERT INTO lounges (lounge_id, terminal_id, name, capacity)
    SELECT lounge_id, terminal_id, name, capacity FROM lotnisko_legacy.lounges;

    INSERT INTO lounge_access (access_id, passenger_id, access_type, valid_from, valid_until)
    SELECT access_id, passenger_id, access_type, valid_from, valid_until FROM lotnisko_legacy.lounge_access;

    INSERT INTO lounge_visits (visit_id, access_id, lounge_id, entry_time, exit_time)
    SELECT visit_id, access_id, lounge_id, entry_time, exit_time FROM lotnisko_legacy.lounge_visits;

    INSERT INTO loyalty_program (loyalty_id, passenger_id, points, card_number)
    SELECT loyalty_id, passenger_id, points, card_number FROM lotnisko_legacy.loyalty_program;

    IF @apply_legacy_import = 1 THEN
        COMMIT;
        SELECT 'Legacy import committed' AS result;
    ELSE
        ROLLBACK;
        SELECT 'Legacy import validated and rolled back' AS result;
    END IF;
END//
DELIMITER ;
