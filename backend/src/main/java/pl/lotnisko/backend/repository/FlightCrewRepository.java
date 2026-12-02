package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FlightCrew save(FlightCrew assignment) {
        if (assignment.getFlightCrewId() != null) {
            badRequest("Do not provide flightCrewId");
        }

        if (assignment.getFlight() == null
                || assignment.getFlight().getFlightId() == null
                || assignment.getEmployee() == null
                || assignment.getEmployee().getEmployeeId() == null) {
            badRequest("Provide flight.flightId and employee.employeeId");
        }

        if (assignment.getRole() == null
                || !List.of(
                "captain", "first_officer", "cabin_crew", "ground_staff"
        ).contains(assignment.getRole())) {
            badRequest("Invalid crew role");
        }

        if (assignment.getDutyStart() == null
                || assignment.getDutyEnd() == null
                || !assignment.getDutyEnd().isAfter(assignment.getDutyStart())) {
            badRequest("Duty end must be after duty start");
        }

        if (assignment.getStatus() == null) {
            assignment.setStatus("assigned");
        }

        if (!List.of(
                "assigned", "confirmed", "completed", "cancelled"
        ).contains(assignment.getStatus())) {
            badRequest("Invalid crew assignment status");
        }

        Integer flightId = assignment.getFlight().getFlightId();
        Integer employeeId = assignment.getEmployee().getEmployeeId();

        List<Integer> flightIds = jdbcTemplate.query(
                "SELECT flight_id FROM flights WHERE flight_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("flight_id"),
                flightId
        );

        if (flightIds.isEmpty()) {
            badRequest("The specified flight does not exist");
        }

        List<Integer> employeeIds = jdbcTemplate.query(
                """
                SELECT employee_id FROM employees
                WHERE employee_id = ? FOR UPDATE
                """,
                (resultSet, rowNumber) -> resultSet.getInt("employee_id"),
                employeeId
        );

        if (employeeIds.isEmpty()) {
            badRequest("The specified employee does not exist");
        }

        if (!"ground_staff".equals(assignment.getRole())) {
            Integer matchingAirlines = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM employees e
                    JOIN flights f ON f.flight_id = ?
                    JOIN aircraft a ON a.aircraft_id = f.aircraft_id
                    WHERE e.employee_id = ?
                      AND e.airline_id = a.airline_id
                    """,
                    Integer.class,
                    flightId,
                    employeeId
            );

            if (matchingAirlines == null || matchingAirlines == 0) {
                badRequest("Flight crew must belong to the aircraft airline");
            }
        }

        if (!"cancelled".equals(assignment.getStatus())) {
            Integer overlapCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*) FROM flight_crew
                    WHERE employee_id = ?
                      AND status <> 'cancelled'
                      AND duty_start < ?
                      AND duty_end > ?
                    """,
                    Integer.class,
                    employeeId,
                    LocalDateTime.ofInstant(
                            assignment.getDutyEnd(), ZoneOffset.UTC
                    ),
                    LocalDateTime.ofInstant(
                            assignment.getDutyStart(), ZoneOffset.UTC
                    )
            );

            if (overlapCount != null && overlapCount > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The employee already has an overlapping duty"
                );
            }
        }

        String sql = """
                INSERT INTO flight_crew
                    (flight_id, employee_id, role, duty_start, duty_end, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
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
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The employee is already assigned to this flight",
                    exception
            );
        }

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

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}