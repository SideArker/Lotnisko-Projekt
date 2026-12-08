package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class PassengerRepository {

    private final JdbcTemplate jdbcTemplate;

    public PassengerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM passengers p
            JOIN countries c ON c.country_code = p.citizenship_country_code
            """;

    private final RowMapper<Passenger> mapper = (resultSet, rowNumber) -> {
        Country country = new Country();
        country.setCountryCode(resultSet.getString("country_code"));
        country.setName(resultSet.getString("country_name"));
        country.setPhonePrefix(resultSet.getString("phone_prefix"));

        Passenger passenger = new Passenger();
        passenger.setPassengerId(resultSet.getInt("passenger_id"));
        passenger.setFirstName(resultSet.getString("first_name"));
        passenger.setLastName(resultSet.getString("last_name"));
        passenger.setPhoneNumber(resultSet.getString("phone_number"));
        passenger.setEmail(resultSet.getString("email"));
        passenger.setCitizenshipCountry(country);
        return passenger;
    };

    public List<Passenger> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Optional<Passenger> findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE p.passenger_id = ?", mapper, id
        ).stream().findFirst();
    }

    public Passenger save(Passenger passenger) {
        String countryCode = passenger.getCitizenshipCountry().getCountryCode();

        String sql = """
                INSERT INTO passengers
                    (first_name, last_name, phone_number, email,
                     citizenship_country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, passenger.getFirstName());
            statement.setString(2, passenger.getLastName());
            statement.setString(3, passenger.getPhoneNumber());
            statement.setString(4, passenger.getEmail());
            statement.setString(5, countryCode);
            return statement;
        }, keyHolder);


        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("The database did not return the generated passenger ID");
        }

        return findById(id.intValue()).orElseThrow(
                () -> new IllegalStateException("The saved passenger could not be retrieved")
        );
    }

    public List<Passenger> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY p.passenger_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM passengers", Long.class);
        return count == null ? 0 : count;
    }

    public void update(Passenger passenger) {
        jdbcTemplate.update("""
                UPDATE passengers
                SET first_name = ?, last_name = ?, phone_number = ?, email = ?, citizenship_country_code = ?
                WHERE passenger_id = ?
                """,
                passenger.getFirstName(), passenger.getLastName(), passenger.getPhoneNumber(),
                passenger.getEmail(), passenger.getCitizenshipCountry().getCountryCode(),
                passenger.getPassengerId());
    }
}
