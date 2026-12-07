CREATE TABLE countries (
    country_code VARCHAR(2) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    phone_prefix VARCHAR(8)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE airlines (
    airline_id INT AUTO_INCREMENT PRIMARY KEY,
    iata_code VARCHAR(2) NOT NULL,
    icao_code VARCHAR(3) NOT NULL,
    name VARCHAR(255) NOT NULL,
    emergency_phone_number VARCHAR(20) NOT NULL,
    country_code VARCHAR(2) NOT NULL,
    CONSTRAINT uq_airlines_iata UNIQUE (iata_code),
    CONSTRAINT uq_airlines_icao UNIQUE (icao_code),
    CONSTRAINT fk_airlines_country FOREIGN KEY (country_code) REFERENCES countries (country_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE airports (
    airport_id INT AUTO_INCREMENT PRIMARY KEY,
    iata_code VARCHAR(3) NOT NULL,
    icao_code VARCHAR(4) NOT NULL,
    name VARCHAR(255) NOT NULL,
    city VARCHAR(255) NOT NULL,
    country_code VARCHAR(2) NOT NULL,
    CONSTRAINT uq_airports_iata UNIQUE (iata_code),
    CONSTRAINT uq_airports_icao UNIQUE (icao_code),
    CONSTRAINT fk_airports_country FOREIGN KEY (country_code) REFERENCES countries (country_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE aircraft (
    aircraft_id INT AUTO_INCREMENT PRIMARY KEY,
    airline_id INT NOT NULL,
    model VARCHAR(255) NOT NULL,
    registration VARCHAR(255) NOT NULL,
    seats INT NOT NULL,
    CONSTRAINT uq_aircraft_registration UNIQUE (registration),
    CONSTRAINT fk_aircraft_airline FOREIGN KEY (airline_id) REFERENCES airlines (airline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE passengers (
    passenger_id INT AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20),
    email VARCHAR(255) NOT NULL,
    citizenship_country_code VARCHAR(2) NOT NULL,
    CONSTRAINT uq_passengers_email UNIQUE (email),
    CONSTRAINT fk_passengers_country FOREIGN KEY (citizenship_country_code) REFERENCES countries (country_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE terminals (
    terminal_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255),
    terminal_type VARCHAR(20),
    status VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE gates (
    gate_id INT AUTO_INCREMENT PRIMARY KEY,
    terminal_id INT NOT NULL,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_gates_terminal FOREIGN KEY (terminal_id) REFERENCES terminals (terminal_id),
    CONSTRAINT ck_gates_status CHECK (BINARY status IN ('open', 'closed', 'maintenance'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE flights (
    flight_id INT AUTO_INCREMENT PRIMARY KEY,
    aircraft_id INT NOT NULL,
    flight_number VARCHAR(10) NOT NULL,
    origin_airport_id INT NOT NULL,
    destination_airport_id INT NOT NULL,
    departure_time DATETIME(6) NOT NULL,
    arrival_time DATETIME(6) NOT NULL,
    actual_departure_time DATETIME(6),
    actual_arrival_time DATETIME(6),
    status VARCHAR(255) NOT NULL,
    gate_id INT,
    CONSTRAINT uq_flights_number_departure UNIQUE (flight_number, departure_time),
    CONSTRAINT fk_flights_aircraft FOREIGN KEY (aircraft_id) REFERENCES aircraft (aircraft_id),
    CONSTRAINT fk_flights_origin FOREIGN KEY (origin_airport_id) REFERENCES airports (airport_id),
    CONSTRAINT fk_flights_destination FOREIGN KEY (destination_airport_id) REFERENCES airports (airport_id),
    CONSTRAINT fk_flights_gate FOREIGN KEY (gate_id) REFERENCES gates (gate_id),
    CONSTRAINT ck_flights_status CHECK (BINARY status IN (
        'scheduled', 'boarding', 'departed', 'arrived', 'delayed', 'cancelled', 'diverted'
    ))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE tickets (
    ticket_id UUID PRIMARY KEY,
    passenger_id INT NOT NULL,
    flight_id INT NOT NULL,
    seat_number VARCHAR(255) NOT NULL,
    travel_class VARCHAR(255) NOT NULL,
    price DECIMAL(38, 2) NOT NULL,
    purchase_date DATETIME(6) NOT NULL,
    status VARCHAR(255),
    CONSTRAINT uq_tickets_flight_seat UNIQUE (flight_id, seat_number),
    CONSTRAINT uq_tickets_flight_passenger UNIQUE (flight_id, passenger_id),
    CONSTRAINT fk_tickets_passenger FOREIGN KEY (passenger_id) REFERENCES passengers (passenger_id),
    CONSTRAINT fk_tickets_flight FOREIGN KEY (flight_id) REFERENCES flights (flight_id),
    CONSTRAINT ck_tickets_travel_class CHECK (BINARY travel_class IN ('economy', 'premium_economy', 'business', 'first'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE baggage (
    baggage_id INT AUTO_INCREMENT PRIMARY KEY,
    ticket_id UUID NOT NULL,
    tag_number VARCHAR(255) NOT NULL,
    weight_kg DECIMAL(5, 2) NOT NULL,
    baggage_type VARCHAR(20) NOT NULL DEFAULT 'checked',
    status VARCHAR(20) NOT NULL DEFAULT 'registered',
    CONSTRAINT uq_baggage_tag UNIQUE (tag_number),
    CONSTRAINT fk_baggage_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (ticket_id),
    CONSTRAINT ck_baggage_type CHECK (BINARY baggage_type IN ('checked', 'cabin', 'special')),
    CONSTRAINT ck_baggage_status CHECK (BINARY status IN ('registered', 'loaded', 'in_transit', 'arrived', 'lost'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE employees (
    employee_id INT AUTO_INCREMENT PRIMARY KEY,
    airline_id INT,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    position VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(255) NOT NULL,
    date_of_birth DATE NOT NULL,
    date_of_employment DATE NOT NULL,
    CONSTRAINT uq_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_airline FOREIGN KEY (airline_id) REFERENCES airlines (airline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE certificates (
    certificate_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    CONSTRAINT uq_certificates_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE employee_certificates (
    employee_certificate_id INT AUTO_INCREMENT PRIMARY KEY,
    employee_id INT NOT NULL,
    certificate_id INT NOT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE,
    CONSTRAINT uq_employee_certificate_issue UNIQUE (employee_id, certificate_id, issue_date),
    CONSTRAINT fk_employee_certificates_employee FOREIGN KEY (employee_id) REFERENCES employees (employee_id),
    CONSTRAINT fk_employee_certificates_certificate FOREIGN KEY (certificate_id) REFERENCES certificates (certificate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE flight_crew (
    flight_crew_id INT AUTO_INCREMENT PRIMARY KEY,
    flight_id INT NOT NULL,
    employee_id INT NOT NULL,
    role VARCHAR(20) NOT NULL,
    duty_start DATETIME(6) NOT NULL,
    duty_end DATETIME(6) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'assigned',
    CONSTRAINT uq_crew_member_per_flight UNIQUE (flight_id, employee_id),
    CONSTRAINT fk_flight_crew_flight FOREIGN KEY (flight_id) REFERENCES flights (flight_id),
    CONSTRAINT fk_flight_crew_employee FOREIGN KEY (employee_id) REFERENCES employees (employee_id),
    CONSTRAINT ck_flight_crew_role CHECK (BINARY role IN ('captain', 'first_officer', 'cabin_crew', 'ground_staff')),
    CONSTRAINT ck_flight_crew_status CHECK (BINARY status IN ('assigned', 'confirmed', 'completed', 'cancelled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE lounges (
    lounge_id INT AUTO_INCREMENT PRIMARY KEY,
    terminal_id INT NOT NULL,
    name VARCHAR(255) NOT NULL,
    capacity INT,
    CONSTRAINT uq_lounge_per_terminal UNIQUE (terminal_id, name),
    CONSTRAINT fk_lounges_terminal FOREIGN KEY (terminal_id) REFERENCES terminals (terminal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE lounge_access (
    access_id INT AUTO_INCREMENT PRIMARY KEY,
    passenger_id INT NOT NULL,
    access_type VARCHAR(20) NOT NULL DEFAULT 'loyalty',
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    CONSTRAINT fk_lounge_access_passenger FOREIGN KEY (passenger_id) REFERENCES passengers (passenger_id),
    CONSTRAINT ck_lounge_access_type CHECK (BINARY access_type IN ('loyalty', 'business_class', 'paid', 'other'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE lounge_visits (
    visit_id INT AUTO_INCREMENT PRIMARY KEY,
    access_id INT NOT NULL,
    lounge_id INT NOT NULL,
    entry_time DATETIME(6) NOT NULL,
    exit_time DATETIME(6),
    CONSTRAINT fk_lounge_visits_access FOREIGN KEY (access_id) REFERENCES lounge_access (access_id),
    CONSTRAINT fk_lounge_visits_lounge FOREIGN KEY (lounge_id) REFERENCES lounges (lounge_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE loyalty_program (
    loyalty_id INT AUTO_INCREMENT PRIMARY KEY,
    passenger_id INT NOT NULL,
    points INT NOT NULL DEFAULT 0,
    card_number VARCHAR(255) NOT NULL,
    CONSTRAINT uq_loyalty_passenger UNIQUE (passenger_id),
    CONSTRAINT uq_loyalty_card UNIQUE (card_number),
    CONSTRAINT fk_loyalty_passenger FOREIGN KEY (passenger_id) REFERENCES passengers (passenger_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
