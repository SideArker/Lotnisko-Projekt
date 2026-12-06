package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Employee;

import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

@Repository
public class EmployeeRepository {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String COLUMNS = """
            e.employee_id, e.first_name, e.last_name,
            e.`position`, e.phone_number AS employee_phone,
            e.email AS employee_email,
            e.date_of_birth, e.date_of_employment,
            """ + AirlineRepository.COLUMNS;

    static final String FROM_CLAUSE = """
             FROM employees e
             LEFT JOIN airlines a ON a.airline_id = e.airline_id
             LEFT JOIN countries c ON c.country_code = a.country_code
            """;

    static final RowMapper<Employee> MAPPER = (resultSet, rowNumber) -> {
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

        if (resultSet.getObject("airline_id", Integer.class) != null) {
            employee.setAirline(
                    AirlineRepository.MAPPER.mapRow(resultSet, rowNumber)
            );
        }

        return employee;
    };

    private static final String SELECT = "SELECT " + COLUMNS + FROM_CLAUSE;

    public List<Employee> findAll() {
        return jdbcTemplate.query(SELECT, MAPPER);
    }

    @Transactional
    public Employee save(Employee employee) {
        if (employee.getEmployeeId() != null) {
            badRequest("Do not provide employeeId");
        }

        validateText(employee.getFirstName(), 100, "firstName");
        validateText(employee.getLastName(), 100, "lastName");
        validateText(employee.getPosition(), 100, "position");
        validateText(employee.getPhoneNumber(), 20, "phoneNumber");
        validateText(employee.getEmail(), 255, "email");

        if (employee.getDateOfBirth() == null
                || employee.getDateOfEmployment() == null
                || !employee.getDateOfEmployment()
                .isAfter(employee.getDateOfBirth())) {
            badRequest("The employment date must be after the date of birth");
        }

        Integer airlineId = employee.getAirline() == null
                ? null : employee.getAirline().getAirlineId();

        if (employee.getAirline() != null && airlineId == null) {
            badRequest("Provide airline.airlineId or airline: null");
        }

        if (airlineId != null) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM airlines WHERE airline_id = ?",
                    Integer.class,
                    airlineId
            );

            if (count == null || count == 0) {
                badRequest("The specified airline does not exist");
            }
        }

        String sql = """
                INSERT INTO employees (
                    airline_id, first_name, last_name, `position`,
                    phone_number, email, date_of_birth, date_of_employment
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                if (airlineId == null) {
                    statement.setNull(1, Types.INTEGER);
                } else {
                    statement.setInt(1, airlineId);
                }

                statement.setString(2, employee.getFirstName());
                statement.setString(3, employee.getLastName());
                statement.setString(4, employee.getPosition());
                statement.setString(5, employee.getPhoneNumber());
                statement.setString(6, employee.getEmail());
                statement.setObject(7, employee.getDateOfBirth());
                statement.setObject(8, employee.getDateOfEmployment());

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This employee email address is already in use",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated employee ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE e.employee_id = ?",
                MAPPER,
                id.intValue()
        );
    }

    private static void validateText(String text, int limit, String field) {
        if (text == null || text.isBlank() || text.length() > limit) {
            badRequest("Provide " + field + ", up to " + limit + " characters");
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}