package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.model.Country;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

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
        String countryCode = airline.getCountry().getCountryCode();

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
    public boolean referenceExists(String countryCode) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?", Integer.class, countryCode);
        return count != null && count > 0;
    }

    public Optional<Airline> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE a.airline_id = ?", MAPPER, id).stream().findFirst();
    }

    public void update(Airline airline) {
        jdbcTemplate.update("""
                UPDATE airlines
                SET iata_code = ?, icao_code = ?, name = ?, emergency_phone_number = ?, country_code = ?
                WHERE airline_id = ?
                """,
                airline.getIataCode(), airline.getIcaoCode(), airline.getName(),
                airline.getEmergencyPhoneNumber(), airline.getCountry().getCountryCode(), airline.getAirlineId());
    }
}
