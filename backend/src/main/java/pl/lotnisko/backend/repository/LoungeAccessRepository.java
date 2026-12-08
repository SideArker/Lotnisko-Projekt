package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.LoungeAccess;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

@Repository
public class LoungeAccessRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoungeAccessRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT la.access_id, la.access_type, la.valid_from, la.valid_until,
                   p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM lounge_access la
            JOIN passengers p ON p.passenger_id = la.passenger_id
            JOIN countries c ON c.country_code = p.citizenship_country_code
            """;

    private final RowMapper<LoungeAccess> mapper = (resultSet, rowNumber) -> {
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

        LoungeAccess access = new LoungeAccess();
        access.setAccessId(resultSet.getInt("access_id"));
        access.setAccessType(resultSet.getString("access_type"));
        access.setValidFrom(resultSet.getObject("valid_from", LocalDate.class));
        access.setValidUntil(resultSet.getObject("valid_until", LocalDate.class));
        access.setPassenger(passenger);

        return access;
    };

    public List<LoungeAccess> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public LoungeAccess save(LoungeAccess access) {
        Integer passengerId = access.getPassenger().getPassengerId();

        String sql = """
                INSERT INTO lounge_access
                    (passenger_id, access_type, valid_from, valid_until)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            statement.setInt(1, passengerId);
            statement.setString(2, access.getAccessType());
            statement.setObject(3, access.getValidFrom());
            statement.setObject(4, access.getValidUntil());

            return statement;
        }, keyHolder);

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated access entitlement ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE la.access_id = ?",
                mapper,
                id.intValue()
        );
    }

    public List<LoungeAccess> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY la.access_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM lounge_access", Long.class);
        return count == null ? 0 : count;
    }

    public boolean lockPassenger(Integer passengerId) {
        return !jdbcTemplate.query(
                "SELECT passenger_id FROM passengers WHERE passenger_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("passenger_id"), passengerId).isEmpty();
    }

    public boolean hasOverlap(Integer passengerId, LocalDate validFrom, LocalDate validUntil) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM lounge_access
                WHERE passenger_id = ? AND valid_from <= ? AND valid_until >= ?
                """, Integer.class, passengerId, validUntil, validFrom);
        return count != null && count > 0;
    }
}
