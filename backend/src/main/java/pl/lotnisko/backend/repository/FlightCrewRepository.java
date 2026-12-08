package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Repository
public class FlightCrewRepository {

    private final JdbcTemplate jdbcTemplate;

    public FlightCrewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.COLUMNS + """
            , fc.flight_crew_id, fc.role, fc.duty_start, fc.duty_end,
              fc.status AS crew_status,
              e.employee_id, e.first_name, e.last_name,
              e.`position`, e.phone_number AS employee_phone,
              e.email AS employee_email, e.date_of_birth, e.date_of_employment,
              ea.airline_id AS employee_airline_id,
              ea.iata_code AS employee_airline_iata,
              ea.icao_code AS employee_airline_icao,
              ea.name AS employee_airline_name,
              ea.emergency_phone_number AS employee_airline_phone,
              ec.country_code AS employee_country_code,
              ec.name AS employee_country_name,
              ec.phone_prefix AS employee_country_phone
            """ + FlightRepository.FROM_CLAUSE + """
             JOIN flight_crew fc ON fc.flight_id = f.flight_id
             JOIN employees e ON e.employee_id = fc.employee_id
             LEFT JOIN airlines ea ON ea.airline_id = e.airline_id
             LEFT JOIN countries ec ON ec.country_code = ea.country_code
            """;

    private final RowMapper<FlightCrew> mapper = (resultSet, rowNumber) -> {
        Employee employee = new Employee();
        employee.setEmployeeId(resultSet.getInt("employee_id"));
        employee.setFirstName(resultSet.getString("first_name"));
        employee.setLastName(resultSet.getString("last_name"));
        employee.setPosition(resultSet.getString("position"));
        employee.setPhoneNumber(resultSet.getString("employee_phone"));
        employee.setEmail(resultSet.getString("employee_email"));
        employee.setDateOfBirth(
                resultSet.getObject("date_of_birth", LocalDate.class)
        );
        employee.setDateOfEmployment(
                resultSet.getObject("date_of_employment", LocalDate.class)
        );

        Integer airlineId = resultSet.getObject(
                "employee_airline_id", Integer.class
        );

        if (airlineId != null) {
            Airline airline = new Airline();
            airline.setAirlineId(airlineId);
            airline.setIataCode(resultSet.getString("employee_airline_iata"));
            airline.setIcaoCode(resultSet.getString("employee_airline_icao"));
            airline.setName(resultSet.getString("employee_airline_name"));
            airline.setEmergencyPhoneNumber(
                    resultSet.getString("employee_airline_phone")
            );
            airline.setCountry(
                    FlightRepository.mapCountry(resultSet, "employee_country_")
            );
            employee.setAirline(airline);
        }

        FlightCrew assignment = new FlightCrew();
        assignment.setFlightCrewId(resultSet.getInt("flight_crew_id"));
        assignment.setFlight(FlightRepository.mapFlight(resultSet));
        assignment.setEmployee(employee);
        assignment.setRole(resultSet.getString("role"));
        assignment.setDutyStart(
                FlightRepository.readInstant(resultSet, "duty_start")
        );
        assignment.setDutyEnd(
                FlightRepository.readInstant(resultSet, "duty_end")
        );
        assignment.setStatus(resultSet.getString("crew_status"));

        return assignment;
    };

    public List<FlightCrew> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public FlightCrew save(FlightCrew assignment) {
        Integer flightId = assignment.getFlight().getFlightId();
        Integer employeeId = assignment.getEmployee().getEmployeeId();

        String sql = """
                INSERT INTO flight_crew
                    (flight_id, employee_id, role, duty_start, duty_end, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            statement.setInt(1, flightId);
            statement.setInt(2, employeeId);
            statement.setString(3, assignment.getRole());
            FlightRepository.setInstant(
                    statement, 4, assignment.getDutyStart()
            );
            FlightRepository.setInstant(
                    statement, 5, assignment.getDutyEnd()
            );
            statement.setString(6, assignment.getStatus());

            return statement;
        }, keyHolder);


        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated crew assignment ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE fc.flight_crew_id = ?",
                mapper,
                id.intValue()
        );
    }

    public List<FlightCrew> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY fc.flight_crew_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM flight_crew", Long.class);
        return count == null ? 0 : count;
    }

    public boolean lockFlight(Integer flightId) {
        return !jdbcTemplate.query(
                "SELECT flight_id FROM flights WHERE flight_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("flight_id"), flightId).isEmpty();
    }

    public boolean lockEmployee(Integer employeeId) {
        return !jdbcTemplate.query(
                "SELECT employee_id FROM employees WHERE employee_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("employee_id"), employeeId).isEmpty();
    }

    public boolean matchesAirline(Integer flightId, Integer employeeId) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM employees e
                JOIN flights f ON f.flight_id = ?
                JOIN aircraft a ON a.aircraft_id = f.aircraft_id
                WHERE e.employee_id = ? AND e.airline_id = a.airline_id
                """, Integer.class, flightId, employeeId);
        return count != null && count > 0;
    }

    public boolean hasOverlappingDuty(Integer employeeId, Instant dutyStart, Instant dutyEnd) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM flight_crew
                WHERE employee_id = ? AND status <> 'cancelled'
                  AND duty_start < ? AND duty_end > ?
                """, Integer.class, employeeId,
                LocalDateTime.ofInstant(dutyEnd, ZoneOffset.UTC),
                LocalDateTime.ofInstant(dutyStart, ZoneOffset.UTC));
        return count != null && count > 0;
    }

    public Optional<FlightCrew> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE fc.flight_crew_id = ?", mapper, id).stream().findFirst();
    }

    public boolean lockById(Integer id) {
        return !jdbcTemplate.query(
                "SELECT flight_crew_id FROM flight_crew WHERE flight_crew_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("flight_crew_id"), id).isEmpty();
    }

    public void updateStatus(Integer id, String status) {
        jdbcTemplate.update("UPDATE flight_crew SET status = ? WHERE flight_crew_id = ?", status, id);
    }
}
