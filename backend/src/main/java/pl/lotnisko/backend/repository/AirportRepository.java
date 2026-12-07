package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.model.Country;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class AirportRepository {

    private final JdbcTemplate jdbcTemplate;

    public AirportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT a.airport_id, a.iata_code, a.icao_code,
                   a.name AS airport_name, a.city,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM airports a
            LEFT JOIN countries c ON c.country_code = a.country_code
            """;

    private final RowMapper<Airport> mapper = (resultSet, rowNumber) -> {
        Airport airport = new Airport();
        airport.setAirportId(resultSet.getInt("airport_id"));
        airport.setIataCode(resultSet.getString("iata_code"));
        airport.setIcaoCode(resultSet.getString("icao_code"));
        airport.setName(resultSet.getString("airport_name"));
        airport.setCity(resultSet.getString("city"));

        String countryCode = resultSet.getString("country_code");

        if (countryCode != null) {
            Country country = new Country();
            country.setCountryCode(countryCode);
            country.setName(resultSet.getString("country_name"));
            country.setPhonePrefix(resultSet.getString("phone_prefix"));
            airport.setCountry(country);
        } else {
            airport.setCountry(null);
        }

        return airport;
    };

    public List<Airport> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Optional<Airport> findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE a.airport_id = ?", mapper, id
        ).stream().findFirst();
    }

    public Airport save(Airport airport) {
        if (airport.getAirportId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Do not provide airportId when creating an airport"
            );
        }

        if (airport.getCountry() == null
                || airport.getCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide country.countryCode"
            );
        }

        String countryCode = airport.getCountry().getCountryCode();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class,
                countryCode
        );

        if (count == null || count == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The specified country does not exist"
            );
        }

        if (airport.getIataCode() == null
                || !airport.getIataCode().matches("[A-Z]{3}")
                || airport.getIcaoCode() == null
                || !airport.getIcaoCode().matches("[A-Z]{4}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "IATA must contain 3 uppercase letters and ICAO must contain 4 uppercase letters"
            );
        }

        if (airport.getName() == null || airport.getName().isBlank()
                || airport.getCity() == null || airport.getCity().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide an airport name and city"
            );
        }

        String sql = """
                INSERT INTO airports
                    (iata_code, icao_code, name, city, country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                );

                statement.setString(1, airport.getIataCode());
                statement.setString(2, airport.getIcaoCode());
                statement.setString(3, airport.getName());
                statement.setString(4, airport.getCity());
                statement.setString(5, countryCode);

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException(
                    "Airport with IATA code " + airport.getIataCode()
                            + " or ICAO code " + airport.getIcaoCode()
                            + " already exists", exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException(
                    "The database did not return the generated airport ID"
            );
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE a.airport_id = ?",
                mapper,
                id.intValue()
        );
    }
}
