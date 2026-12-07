package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class FlightRepository {

    private final JdbcTemplate jdbcTemplate;

    public FlightRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String COLUMNS = """
            f.flight_id, f.flight_number, f.departure_time, f.arrival_time,
            f.actual_departure_time, f.actual_arrival_time,
            f.status AS flight_status,
            s.aircraft_id, s.model, s.registration, s.seats,
            a.airline_id, a.iata_code AS airline_iata,
            a.icao_code AS airline_icao,
            a.name AS airline_name, a.emergency_phone_number,
            c.country_code AS airline_country_code,
            c.name AS airline_country_name,
            c.phone_prefix AS airline_country_phone,
            o.airport_id AS origin_id, o.iata_code AS origin_iata,
            o.icao_code AS origin_icao, o.name AS origin_name,
            o.city AS origin_city,
            oc.country_code AS origin_country_code,
            oc.name AS origin_country_name,
            oc.phone_prefix AS origin_country_phone,
            d.airport_id AS destination_id,
            d.iata_code AS destination_iata,
            d.icao_code AS destination_icao,
            d.name AS destination_name, d.city AS destination_city,
            dc.country_code AS destination_country_code,
            dc.name AS destination_country_name,
            dc.phone_prefix AS destination_country_phone,
            g.gate_id, g.name AS gate_name, g.status AS gate_status,
            te.terminal_id, te.name AS terminal_name, te.terminal_type,
            te.status AS terminal_status
            """;

    static final String FROM_CLAUSE = """
             FROM flights f
             JOIN aircraft s ON s.aircraft_id = f.aircraft_id
             JOIN airlines a ON a.airline_id = s.airline_id
             JOIN countries c ON c.country_code = a.country_code
             JOIN airports o ON o.airport_id = f.origin_airport_id
             JOIN countries oc ON oc.country_code = o.country_code
             JOIN airports d ON d.airport_id = f.destination_airport_id
             JOIN countries dc ON dc.country_code = d.country_code
             LEFT JOIN gates g ON g.gate_id = f.gate_id
             LEFT JOIN terminals te ON te.terminal_id = g.terminal_id
            """;

    private static final String SELECT = "SELECT " + COLUMNS + FROM_CLAUSE;

    public List<Flight> findAll() {
        return jdbcTemplate.query(
                SELECT,
                (resultSet, rowNumber) -> mapFlight(resultSet)
        );
    }

    public Optional<Flight> findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE f.flight_id = ?",
                (resultSet, rowNumber) -> mapFlight(resultSet),
                id
        ).stream().findFirst();
    }

    public Optional<Flight> findByIdForUpdate(Integer id) {
        List<Integer> foundIds = jdbcTemplate.query(
                "SELECT flight_id FROM flights WHERE flight_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt(1),
                id
        );

        return foundIds.isEmpty() ? Optional.empty() : findById(id);
    }

    public List<Flight> search(
            String origin,
            String destination,
            LocalDate date,
            int page,
            int size
    ) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();

        if (origin != null) {
            sql.append(" AND o.iata_code = ?");
            parameters.add(origin);
        }

        if (destination != null) {
            sql.append(" AND d.iata_code = ?");
            parameters.add(destination);
        }

        if (date != null) {
            sql.append(" AND f.departure_time >= ? AND f.departure_time < ?");
            parameters.add(date.atStartOfDay());
            parameters.add(date.plusDays(1).atStartOfDay());
        }

        sql.append(" ORDER BY f.departure_time, f.flight_id LIMIT ? OFFSET ?");
        parameters.add(size);
        parameters.add((long) page * size);

        return jdbcTemplate.query(
                sql.toString(),
                (resultSet, rowNumber) -> mapFlight(resultSet),
                parameters.toArray()
        );
    }



    public Flight save(Flight flight) {
        if (flight.getFlightId() != null) {
            badRequest("Do not provide flightId when creating a flight");
        }

        if (flight.getAircraft() == null
                || flight.getAircraft().getAircraftId() == null
                || flight.getOriginAirport() == null
                || flight.getOriginAirport().getAirportId() == null
                || flight.getDestinationAirport() == null
                || flight.getDestinationAirport().getAirportId() == null) {
            badRequest("Provide the aircraft, origin airport and destination airport");
        }

        Integer aircraft = flight.getAircraft().getAircraftId();
        Integer originAirportId = flight.getOriginAirport().getAirportId();
        Integer destinationAirportId = flight.getDestinationAirport().getAirportId();

        if (originAirportId.equals(destinationAirportId)) {
            badRequest("Origin and destination airports must be different");
        }

        if (flight.getFlightNumber() == null
                || flight.getFlightNumber().isBlank()
                || flight.getFlightNumber().length() > 10) {
            badRequest("Provide a flight number of up to 10 characters");
        }

        if (flight.getDepartureTime() == null
                || flight.getArrivalTime() == null
                || !flight.getArrivalTime().isAfter(flight.getDepartureTime())) {
            badRequest("Arrival must be after departure");
        }

        if (flight.getActualDepartureTime() != null
                && flight.getActualArrivalTime() != null
                && flight.getActualArrivalTime()
                .isBefore(flight.getActualDepartureTime())) {
            badRequest("Actual arrival must not be before actual departure");
        }

        if (flight.getStatus() == null) {
            flight.setStatus("scheduled");
        }

        if (!List.of(
                "scheduled", "boarding", "departed", "arrived",
                "delayed", "cancelled", "diverted"
        ).contains(flight.getStatus())) {
            badRequest("Invalid flight status");
        }

        requireExists(
                "SELECT COUNT(*) FROM aircraft WHERE aircraft_id = ?",
                aircraft,
                "aircraft"
        );

        requireExists(
                "SELECT COUNT(*) FROM airports WHERE airport_id = ?",
                originAirportId,
                "origin airport"
        );

        requireExists(
                "SELECT COUNT(*) FROM airports WHERE airport_id = ?",
                destinationAirportId,
                "destination airport"
        );

        Integer gate = flight.getGate() == null
                ? null : flight.getGate().getGateId();

        if (flight.getGate() != null && gate == null) {
            badRequest("Provide gateId or gate: null");
        }

        if (gate != null) {
            requireExists(
                    "SELECT COUNT(*) FROM gates WHERE gate_id = ?",
                    gate,
                    "gate"
            );
        }

        String sql = """
                INSERT INTO flights (
                    aircraft_id, flight_number, origin_airport_id,
                    destination_airport_id, departure_time, arrival_time,
                    actual_departure_time, actual_arrival_time, status, gate_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                );

                statement.setInt(1, aircraft);
                statement.setString(2, flight.getFlightNumber());
                statement.setInt(3, originAirportId);
                statement.setInt(4, destinationAirportId);
                setInstant(statement, 5, flight.getDepartureTime());
                setInstant(statement, 6, flight.getArrivalTime());
                setInstant(statement, 7, flight.getActualDepartureTime());
                setInstant(statement, 8, flight.getActualArrivalTime());
                statement.setString(9, flight.getStatus());

                if (gate == null) {
                    statement.setNull(10, Types.INTEGER);
                } else {
                    statement.setInt(10, gate);
                }

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A flight with this number and departure time already exists",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated flight ID");
        }

        return findById(id.intValue()).orElseThrow();
    }

    static Flight mapFlight(ResultSet resultSet) throws SQLException {
        Airline airline = new Airline();
        airline.setAirlineId(resultSet.getInt("airline_id"));
        airline.setIataCode(resultSet.getString("airline_iata"));
        airline.setIcaoCode(resultSet.getString("airline_icao"));
        airline.setName(resultSet.getString("airline_name"));
        airline.setEmergencyPhoneNumber(
                resultSet.getString("emergency_phone_number")
        );
        airline.setCountry(mapCountry(resultSet, "airline_country_"));

        Aircraft aircraft = new Aircraft();
        aircraft.setAircraftId(resultSet.getInt("aircraft_id"));
        aircraft.setModel(resultSet.getString("model"));
        aircraft.setRegistration(resultSet.getString("registration"));
        aircraft.setSeats(resultSet.getInt("seats"));
        aircraft.setAirline(airline);

        Flight flight = new Flight();
        flight.setFlightId(resultSet.getInt("flight_id"));
        flight.setFlightNumber(resultSet.getString("flight_number"));
        flight.setAircraft(aircraft);
        flight.setOriginAirport(mapAirport(resultSet, "origin_"));
        flight.setDestinationAirport(mapAirport(resultSet, "destination_"));
        flight.setDepartureTime(readInstant(resultSet, "departure_time"));
        flight.setArrivalTime(readInstant(resultSet, "arrival_time"));
        flight.setActualDepartureTime(
                readInstant(resultSet, "actual_departure_time")
        );
        flight.setActualArrivalTime(
                readInstant(resultSet, "actual_arrival_time")
        );
        flight.setStatus(resultSet.getString("flight_status"));

        Integer gateId = resultSet.getObject("gate_id", Integer.class);

        if (gateId != null) {
            Terminal terminal = new Terminal();
            terminal.setTerminalId(resultSet.getInt("terminal_id"));
            terminal.setName(resultSet.getString("terminal_name"));
            terminal.setTerminalType(resultSet.getString("terminal_type"));
            terminal.setStatus(resultSet.getString("terminal_status"));

            Gate gate = new Gate();
            gate.setGateId(gateId);
            gate.setName(resultSet.getString("gate_name"));
            gate.setStatus(resultSet.getString("gate_status"));
            gate.setTerminal(terminal);

            flight.setGate(gate);
        }

        return flight;
    }

    static Country mapCountry(
            ResultSet resultSet, String prefix
    ) throws SQLException {
        Country country = new Country();
        country.setCountryCode(resultSet.getString(prefix + "code"));
        country.setName(resultSet.getString(prefix + "name"));
        country.setPhonePrefix(resultSet.getString(prefix + "phone"));
        return country;
    }

    private static Airport mapAirport(
            ResultSet resultSet, String prefix
    ) throws SQLException {
        Airport airport = new Airport();
        airport.setAirportId(resultSet.getInt(prefix + "id"));
        airport.setIataCode(resultSet.getString(prefix + "iata"));
        airport.setIcaoCode(resultSet.getString(prefix + "icao"));
        airport.setName(resultSet.getString(prefix + "name"));
        airport.setCity(resultSet.getString(prefix + "city"));
        airport.setCountry(
                mapCountry(resultSet, prefix + "country_")
        );
        return airport;
    }

    static Instant readInstant(
            ResultSet resultSet, String column
    ) throws SQLException {
        LocalDateTime time = resultSet.getObject(
                column, LocalDateTime.class
        );

        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }

    static void setInstant(
            PreparedStatement statement, int parameterIndex, Instant time
    ) throws SQLException {
        if (time == null) {
            statement.setNull(parameterIndex, Types.TIMESTAMP);
        } else {
            statement.setObject(
                    parameterIndex,
                    LocalDateTime.ofInstant(time, ZoneOffset.UTC)
            );
        }
    }

    private void requireExists(
            String sql, Integer id, String message
    ) {
        Integer count = jdbcTemplate.queryForObject(
                sql, Integer.class, id
        );

        if (count == null || count == 0) {
            badRequest("The specified object does not exist: " + message);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, message
        );
    }
}