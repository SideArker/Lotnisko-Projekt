package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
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
        if (passenger.getPassengerId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Do not provide passengerId"
            );
        }

        if (passenger.getCitizenshipCountry() == null
                || passenger.getCitizenshipCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide citizenshipCountry.countryCode"
            );
        }

        validateText(passenger.getFirstName(), 100, "firstName");
        validateText(passenger.getLastName(), 100, "lastName");
        String phoneNumber = passenger.getPhoneNumber();
        if (phoneNumber != null && phoneNumber.length() > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Field phoneNumber has a maximum length of 20 characters"
            );
        }
        validateText(passenger.getEmail(), 255, "email");

        String countryCode = passenger.getCitizenshipCountry().getCountryCode();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class, countryCode
        );

        if (count == null || count == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The specified country does not exist"
            );
        }

        String sql = """
                INSERT INTO passengers
                    (first_name, last_name, phone_number, email,
                     citizenship_country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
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
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This email address is already in use", exception
            );
        }

        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("The database did not return the generated passenger ID");
        }

        return findById(id.intValue()).orElseThrow(
                () -> new IllegalStateException("The saved passenger could not be retrieved")
        );
    }

    private void validateText(String text, int limit, String field) {
        if (text == null || text.isBlank() || text.length() > limit) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field " + field + " is required, maximum length: " + limit + " characters"
            );
        }
    }
}
