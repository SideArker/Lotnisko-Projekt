package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.model.Country;

import java.sql.Statement;
import java.util.List;

@Repository
public class AirlineRepository {

    private final JdbcTemplate jdbcTemplate;

    public AirlineRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String COLUMNS = """
            a.airline_id, a.iata_code, a.icao_code,
            a.name AS airline_name, a.emergency_phone_number,
            c.country_code, c.name AS country_name, c.phone_prefix
            """;

    static final RowMapper<Airline> MAPPER = (resultSet, rowNumber) -> {
        Country country = new Country();
        country.setCountryCode(resultSet.getString("country_code"));
        country.setName(resultSet.getString("country_name"));
        country.setPhonePrefix(resultSet.getString("phone_prefix"));

        Airline airline = new Airline();
        airline.setAirlineId(resultSet.getInt("airline_id"));
        airline.setIataCode(resultSet.getString("iata_code"));
        airline.setIcaoCode(resultSet.getString("icao_code"));
        airline.setName(resultSet.getString("airline_name"));
        airline.setEmergencyPhoneNumber(
                resultSet.getString("emergency_phone_number")
        );
        airline.setCountry(country);
        return airline;
    };

    private static final String SELECT = "SELECT " + COLUMNS + """
             FROM airlines a
             JOIN countries c ON c.country_code = a.country_code
            """;

    public List<Airline> findAll() {
        return jdbcTemplate.query(SELECT, MAPPER);
    }

    public Airline save(Airline airline) {
        if (airline.getAirlineId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Do not provide airlineId"
            );
        }

        if (airline.getCountry() == null
                || airline.getCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Provide country.countryCode"
            );
        }

        String countryCode = airline.getCountry().getCountryCode();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class, countryCode
        );

        if (count == null || count == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The specified country does not exist"
            );
        }

        if (airline.getIataCode() == null
                || !airline.getIataCode().matches("[A-Z0-9]{2}")
                || airline.getIcaoCode() == null
                || !airline.getIcaoCode().matches("[A-Z]{3}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "IATA must contain 2 uppercase letters or digits; ICAO must contain 3 uppercase letters"
            );
        }

        if (airline.getName() == null || airline.getName().isBlank()
                || airline.getEmergencyPhoneNumber() == null
                || airline.getEmergencyPhoneNumber().isBlank()
                || airline.getEmergencyPhoneNumber().length() > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide a name and a phone number of up to 20 characters"
            );
        }

        String sql = """
                INSERT INTO airlines
                    (iata_code, icao_code, name, emergency_phone_number, country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, airline.getIataCode());
            statement.setString(2, airline.getIcaoCode());
            statement.setString(3, airline.getName());
            statement.setString(4, airline.getEmergencyPhoneNumber());
            statement.setString(5, countryCode);
            return statement;
        }, keyHolder);

        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("The database did not return the generated airline ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE a.airline_id = ?", MAPPER, id.intValue()
        );
    }
}