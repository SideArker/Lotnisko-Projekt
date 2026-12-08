package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Employee;

import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    public Employee save(Employee employee) {
        Integer airlineId = employee.getAirline() == null ? null : employee.getAirline().getAirlineId();

        String sql = """
                INSERT INTO employees (
                    airline_id, first_name, last_name, `position`,
                    phone_number, email, date_of_birth, date_of_employment
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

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

    public List<Employee> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY e.employee_id LIMIT ? OFFSET ?", MAPPER, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM employees", Long.class);
        return count == null ? 0 : count;
    }

    public boolean airlineExists(Integer id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM airlines WHERE airline_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public Optional<Employee> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE e.employee_id = ?", MAPPER, id).stream().findFirst();
    }

    public void update(Employee employee) {
        Integer airlineId = employee.getAirline() == null ? null : employee.getAirline().getAirlineId();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    UPDATE employees
                    SET airline_id = ?, first_name = ?, last_name = ?, `position` = ?,
                        phone_number = ?, email = ?, date_of_birth = ?, date_of_employment = ?
                    WHERE employee_id = ?
                    """);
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
            statement.setInt(9, employee.getEmployeeId());
            return statement;
        });
    }

    /** Active flight duties (not ground staff) that require the employee to belong to the aircraft airline. */
    public long countActiveAirlineDuties(Integer employeeId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM flight_crew
                WHERE employee_id = ? AND role <> 'ground_staff' AND status IN ('assigned', 'confirmed')
                """, Long.class, employeeId);
        return count == null ? 0 : count;
    }

    public boolean lockById(Integer id) {
        return !jdbcTemplate.query(
                "SELECT employee_id FROM employees WHERE employee_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("employee_id"), id).isEmpty();
    }
}
