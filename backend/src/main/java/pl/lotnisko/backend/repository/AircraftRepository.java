package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Aircraft;

import java.sql.Statement;
import java.util.List;

@Repository
public class AircraftRepository {

    private final JdbcTemplate jdbcTemplate;

    public AircraftRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT s.aircraft_id, s.model, s.registration, s.seats,
            """ + AirlineRepository.COLUMNS + """
             FROM aircraft s
             JOIN airlines a ON a.airline_id = s.airline_id
             JOIN countries c ON c.country_code = a.country_code
            """;

    private final RowMapper<Aircraft> mapper = (resultSet, rowNumber) -> {
        Aircraft aircraft = new Aircraft();
        aircraft.setAircraftId(resultSet.getInt("aircraft_id"));
        aircraft.setModel(resultSet.getString("model"));
        aircraft.setRegistration(resultSet.getString("registration"));
        aircraft.setSeats(resultSet.getInt("seats"));
        aircraft.setAirline(
                AirlineRepository.MAPPER.mapRow(resultSet, rowNumber)
        );
        return aircraft;
    };

    public List<Aircraft> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Aircraft save(Aircraft aircraft) {
        Integer airlineId = aircraft.getAirline().getAirlineId();

        String sql = """
                INSERT INTO aircraft (airline_id, model, registration, seats)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, airlineId);
            statement.setString(2, aircraft.getModel());
            statement.setString(3, aircraft.getRegistration());
            statement.setInt(4, aircraft.getSeats());
            return statement;
        }, keyHolder);

        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("The database did not return the generated aircraft ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE s.aircraft_id = ?", mapper, id.intValue()
        );
    }
    public boolean airlineExists(Integer airlineId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM airlines WHERE airline_id = ?", Integer.class, airlineId);
        return count != null && count > 0;
    }
    public List<Aircraft> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY s.aircraft_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM aircraft", Long.class);
        return count == null ? 0 : count;
    }
}
