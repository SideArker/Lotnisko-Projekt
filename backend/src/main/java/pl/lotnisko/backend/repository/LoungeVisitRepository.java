package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class LoungeVisitRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoungeVisitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT v.visit_id, v.entry_time, v.exit_time,
                   la.access_id, la.access_type, la.valid_from, la.valid_until,
                   p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix,
                   l.lounge_id, l.name AS lounge_name, l.capacity,
                   t.terminal_id, t.name AS terminal_name,
                   t.terminal_type, t.status AS terminal_status
            FROM lounge_visits v
            JOIN lounge_access la ON la.access_id = v.access_id
            JOIN passengers p ON p.passenger_id = la.passenger_id
            JOIN countries c ON c.country_code = p.citizenship_country_code
            JOIN lounges l ON l.lounge_id = v.lounge_id
            JOIN terminals t ON t.terminal_id = l.terminal_id
            """;

    private final RowMapper<LoungeVisit> mapper = (resultSet, rowNumber) -> {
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
        access.setValidFrom(
                resultSet.getObject("valid_from", LocalDate.class)
        );
        access.setValidUntil(
                resultSet.getObject("valid_until", LocalDate.class)
        );
        access.setPassenger(passenger);

        Terminal terminal = new Terminal();
        terminal.setTerminalId(resultSet.getInt("terminal_id"));
        terminal.setName(resultSet.getString("terminal_name"));
        terminal.setTerminalType(resultSet.getString("terminal_type"));
        terminal.setStatus(resultSet.getString("terminal_status"));

        Lounge lounge = new Lounge();
        lounge.setLoungeId(resultSet.getInt("lounge_id"));
        lounge.setName(resultSet.getString("lounge_name"));
        lounge.setCapacity(resultSet.getObject("capacity", Integer.class));
        lounge.setTerminal(terminal);

        LoungeVisit visit = new LoungeVisit();
        visit.setVisitId(resultSet.getInt("visit_id"));
        visit.setAccess(access);
        visit.setLounge(lounge);
        visit.setEntryTime(
                FlightRepository.readInstant(resultSet, "entry_time")
        );
        visit.setExitTime(
                FlightRepository.readInstant(resultSet, "exit_time")
        );

        return visit;
    };

    public List<LoungeVisit> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    private LoungeVisit findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE v.visit_id = ?",
                mapper,
                id
        ).stream().findFirst().orElseThrow(
                () -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Visit not found"
                )
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisit save(LoungeVisit visit) {
        if (visit.getVisitId() != null) {
            badRequest("Do not provide visitId");
        }

        if (visit.getAccess() == null
                || visit.getAccess().getAccessId() == null
                || visit.getLounge() == null
                || visit.getLounge().getLoungeId() == null) {
            badRequest("Provide access.accessId and lounge.loungeId");
        }

        if (visit.getEntryTime() == null) {
            badRequest("Provide entryTime");
        }

        if (visit.getExitTime() != null
                && visit.getExitTime().isBefore(visit.getEntryTime())) {
            badRequest("Exit must not be before entry");
        }

        Integer accessId = visit.getAccess().getAccessId();
        Integer loungeId = visit.getLounge().getLoungeId();

        List<Integer> accessIds = jdbcTemplate.query(
                """
                SELECT access_id FROM lounge_access
                WHERE access_id = ? FOR UPDATE
                """,
                (resultSet, rowNumber) -> resultSet.getInt("access_id"),
                accessId
        );

        if (accessIds.isEmpty()) {
            badRequest("The specified access entitlement does not exist");
        }

        if (visit.getExitTime() == null) {
            Long openVisitCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*) FROM lounge_visits
                    WHERE access_id = ? AND exit_time IS NULL
                    """,
                    Long.class,
                    accessId
            );

            if (openVisitCount != null && openVisitCount > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This access entitlement already has an open visit"
                );
            }
        }

        lockLounge(loungeId);

        LocalDate[] validityPeriod = jdbcTemplate.queryForObject(
                """
                SELECT valid_from, valid_until
                FROM lounge_access WHERE access_id = ?
                """,
                (resultSet, rowNumber) -> new LocalDate[]{
                        resultSet.getObject("valid_from", LocalDate.class),
                        resultSet.getObject("valid_until", LocalDate.class)
                },
                accessId
        );

        LocalDate entryDate = visit.getEntryTime()
                .atOffset(ZoneOffset.UTC).toLocalDate();

        if (validityPeriod == null
                || entryDate.isBefore(validityPeriod[0])
                || entryDate.isAfter(validityPeriod[1])) {
            badRequest("The access entitlement is not valid on the entry date");
        }

        if (visit.getExitTime() == null) {
            Integer limit = jdbcTemplate.queryForObject(
                    "SELECT capacity FROM lounges WHERE lounge_id = ?",
                    Integer.class,
                    loungeId
            );

            Long occupied = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*) FROM lounge_visits
                    WHERE lounge_id = ? AND exit_time IS NULL
                    """,
                    Long.class,
                    loungeId
            );

            if (limit != null && occupied != null && occupied >= limit) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The lounge is full"
                );
            }
        }

        String sql = """
                INSERT INTO lounge_visits
                    (access_id, lounge_id, entry_time, exit_time)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            statement.setInt(1, accessId);
            statement.setInt(2, loungeId);
            FlightRepository.setInstant(
                    statement, 3, visit.getEntryTime()
            );
            FlightRepository.setInstant(
                    statement, 4, visit.getExitTime()
            );

            return statement;
        }, keyHolder);

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException(
                    "The database did not return the generated visit ID"
            );
        }

        return findById(id.intValue());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisit closeVisit(Integer visitId, Instant exitTime) {
        if (exitTime == null) {
            badRequest("Provide exitTime");
        }

        List<Integer> loungeIds = jdbcTemplate.query(
                "SELECT lounge_id FROM lounge_visits WHERE visit_id = ?",
                (resultSet, rowNumber) -> resultSet.getInt("lounge_id"),
                visitId
        );

        if (loungeIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Visit not found"
            );
        }

        lockLounge(loungeIds.getFirst());

        List<Integer> visitIds = jdbcTemplate.query(
                """
                SELECT visit_id FROM lounge_visits
                WHERE visit_id = ? FOR UPDATE
                """,
                (resultSet, rowNumber) -> resultSet.getInt("visit_id"),
                visitId
        );

        if (visitIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Visit not found"
            );
        }

        LoungeVisit visit = findById(visitId);

        if (visit.getExitTime() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The visit is already closed"
            );
        }

        if (exitTime.isBefore(visit.getEntryTime())) {
            badRequest("Exit must not be before entry");
        }

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    "UPDATE lounge_visits SET exit_time = ? WHERE visit_id = ?"
            );

            FlightRepository.setInstant(statement, 1, exitTime);
            statement.setInt(2, visitId);
            return statement;
        });

        return findById(visitId);
    }

    private void lockLounge(Integer id) {
        List<Integer> loungeIds = jdbcTemplate.query(
                "SELECT lounge_id FROM lounges WHERE lounge_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("lounge_id"),
                id
        );

        if (loungeIds.isEmpty()) {
            badRequest("The specified lounge does not exist");
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, message
        );
    }
}