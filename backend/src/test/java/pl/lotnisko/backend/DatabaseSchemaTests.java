package pl.lotnisko.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import pl.lotnisko.backend.dto.CreateTicketRequest;
import pl.lotnisko.backend.model.Baggage;
import pl.lotnisko.backend.repository.BaggageRepository;
import pl.lotnisko.backend.repository.TicketRepository;
import pl.lotnisko.backend.service.TicketService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class DatabaseSchemaTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private BaggageRepository baggageRepository;

    @Test
    void requiresAnExistingCountryAndUniquePassengerEmail() {
        String email = UUID.randomUUID() + "@example.test";

        assertThrows(DataIntegrityViolationException.class, () -> insertPassenger(email, null));
        assertThrows(DataIntegrityViolationException.class, () -> insertPassenger(email, "ZZ"));
        insertPassenger(email, "PL");
        assertThrows(DuplicateKeyException.class, () -> insertPassenger(email, "PL"));

        String certificate = "Test " + UUID.randomUUID();
        jdbc.update("INSERT INTO certificates (name) VALUES (?)", certificate);
        assertThrows(DuplicateKeyException.class,
                () -> jdbc.update("INSERT INTO certificates (name) VALUES (?)", certificate));
    }

    @Test
    void storesFlightTimesAndConnectsTicketsAndBaggageByUuid() {
        Fixture fixture = insertFixture();
        CreateTicketRequest request = new CreateTicketRequest();
        request.setFlightId(fixture.flightId());
        request.setPassengerId(fixture.passengerId());
        request.setSeatNumber("1A");
        request.setTravelClass("economy");

        var booked = ticketService.createTicket(request);
        var ticket = ticketRepository.findById(booked.getTicketId()).orElseThrow();
        assertEquals(booked.getTicketId(), ticket.getTicketId());
        assertEquals(Instant.parse("2040-01-02T03:04:05.123456Z"), ticket.getFlight().getDepartureTime());
        assertNull(ticket.getFlight().getGate());

        Baggage baggage = new Baggage();
        baggage.setTicket(ticket);
        baggage.setTagNumber(UUID.randomUUID().toString());
        baggage.setWeightKg(new BigDecimal("12.50"));
        var saved = baggageRepository.save(baggage);
        var reloaded = baggageRepository.findAll().stream()
                .filter(row -> row.getBaggageId().equals(saved.getBaggageId()))
                .findFirst().orElseThrow();
        assertEquals(booked.getTicketId(), reloaded.getTicket().getTicketId());
        assertEquals("registered", reloaded.getStatus());
    }

    @Test
    void rejectsDuplicateBookingsAndInvalidStatusValuesInSql() {
        Fixture fixture = insertFixture();
        int anotherPassenger = insertPassenger(UUID.randomUUID() + "@example.test", "PL");

        insertTicket(fixture.passengerId(), fixture.flightId(), "1A", "economy");
        assertThrows(DuplicateKeyException.class,
                () -> insertTicket(anotherPassenger, fixture.flightId(), "1A", "economy"));
        assertThrows(DuplicateKeyException.class,
                () -> insertTicket(fixture.passengerId(), fixture.flightId(), "1B", "economy"));
        assertThrows(DataIntegrityViolationException.class,
                () -> insertTicket(anotherPassenger, fixture.flightId(), "1B", "Economy"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "UPDATE flights SET status = ? WHERE flight_id = ?", "Scheduled", fixture.flightId()));
        assertThrows(DuplicateKeyException.class, () -> jdbc.update("""
                INSERT INTO flights (aircraft_id, flight_number, origin_airport_id, destination_airport_id,
                    departure_time, arrival_time, status)
                SELECT aircraft_id, flight_number, origin_airport_id, destination_airport_id,
                    departure_time, arrival_time, status FROM flights WHERE flight_id = ?
                """, fixture.flightId()));
    }

    private Fixture insertFixture() {
        int airlineId = jdbc.queryForObject("""
                INSERT INTO airlines (iata_code, icao_code, name, emergency_phone_number, country_code)
                VALUES ('QX', 'XQX', 'Test airline', '+48', 'PL') RETURNING airline_id
                """, Integer.class);
        int aircraftId = jdbc.queryForObject("""
                INSERT INTO aircraft (airline_id, model, registration, seats) VALUES (?, 'Test plane', ?, 10)
                RETURNING aircraft_id
                """, Integer.class, airlineId, UUID.randomUUID().toString());
        int originId = insertAirport("XQX", "XQXX");
        int destinationId = insertAirport("XQY", "XQYY");
        int flightId = jdbc.queryForObject("""
                INSERT INTO flights (aircraft_id, flight_number, origin_airport_id, destination_airport_id,
                    departure_time, arrival_time, status)
                VALUES (?, 'QX101', ?, ?, '2040-01-02 03:04:05.123456', '2040-01-02 05:04:05.123456', 'scheduled')
                RETURNING flight_id
                """, Integer.class, aircraftId, originId, destinationId);
        int passengerId = insertPassenger(UUID.randomUUID() + "@example.test", "PL");
        return new Fixture(flightId, passengerId);
    }

    private int insertAirport(String iata, String icao) {
        return jdbc.queryForObject("""
                INSERT INTO airports (iata_code, icao_code, name, city, country_code)
                VALUES (?, ?, 'Test airport', 'Test city', 'PL') RETURNING airport_id
                """, Integer.class, iata, icao);
    }

    private int insertPassenger(String email, String country) {
        return jdbc.queryForObject("""
                INSERT INTO passengers (first_name, last_name, email, citizenship_country_code)
                VALUES ('Test', 'Passenger', ?, ?) RETURNING passenger_id
                """, Integer.class, email, country);
    }

    private void insertTicket(int passengerId, int flightId, String seat, String travelClass) {
        jdbc.update("""
                INSERT INTO tickets (ticket_id, passenger_id, flight_id, seat_number, travel_class, price, purchase_date)
                VALUES (?, ?, ?, ?, ?, 0, '2040-01-01 03:04:05')
                """, UUID.randomUUID().toString(), passengerId, flightId, seat, travelClass);
    }

    private record Fixture(int flightId, int passengerId) {
    }
}
