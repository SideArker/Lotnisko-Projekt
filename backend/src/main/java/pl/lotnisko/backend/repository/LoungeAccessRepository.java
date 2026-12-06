package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeAccess save(LoungeAccess access) {
        if (access.getAccessId() != null) {
            badRequest("Do not provide accessId");
        }

        if (access.getPassenger() == null
                || access.getPassenger().getPassengerId() == null) {
            badRequest("Provide passenger.passengerId");
        }

        if (access.getValidFrom() == null
                || access.getValidUntil() == null
                || access.getValidUntil().isBefore(access.getValidFrom())) {
            badRequest("Provide a valid access period");
        }

        if (access.getAccessType() == null) {
            access.setAccessType("loyalty");
        }

        if (!List.of("loyalty", "business_class", "paid", "other")
                .contains(access.getAccessType())) {
            badRequest("Invalid access type");
        }

        Integer passengerId = access.getPassenger().getPassengerId();

        List<Integer> passengerIds = jdbcTemplate.query(
                """
                SELECT passenger_id FROM passengers
                WHERE passenger_id = ? FOR UPDATE
                """,
                (resultSet, rowNumber) -> resultSet.getInt("passenger_id"),
                passengerId
        );

        if (passengerIds.isEmpty()) {
            badRequest("The specified passenger does not exist");
        }

        Integer overlapCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM lounge_access
                WHERE passenger_id = ?
                  AND valid_from <= ?
                  AND valid_until >= ?
                """,
                Integer.class,
                passengerId,
                access.getValidUntil(),
                access.getValidFrom()
        );

        if (overlapCount != null && overlapCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The access period overlaps another entitlement for this passenger"
            );
        }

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

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}