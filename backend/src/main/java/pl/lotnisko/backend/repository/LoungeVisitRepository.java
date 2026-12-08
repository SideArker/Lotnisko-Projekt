package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    public Optional<LoungeVisit> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE v.visit_id = ?", mapper, id).stream().findFirst();
    }

    public LoungeVisit save(LoungeVisit visit) {
        Integer accessId = visit.getAccess().getAccessId();
        Integer loungeId = visit.getLounge().getLoungeId();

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

        return findById(id.intValue()).orElseThrow(() -> new IllegalStateException("The saved visit could not be retrieved"));
    }

    public List<LoungeVisit> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY v.visit_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM lounge_visits", Long.class);
        return count == null ? 0 : count;
    }

    public boolean lockAccess(Integer accessId) {
        return !jdbcTemplate.query("SELECT access_id FROM lounge_access WHERE access_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("access_id"), accessId).isEmpty();
    }

    public boolean lockLounge(Integer loungeId) {
        return !jdbcTemplate.query("SELECT lounge_id FROM lounges WHERE lounge_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("lounge_id"), loungeId).isEmpty();
    }

    public boolean lockVisit(Integer visitId) {
        return !jdbcTemplate.query("SELECT visit_id FROM lounge_visits WHERE visit_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("visit_id"), visitId).isEmpty();
    }

    public Optional<Integer> findLoungeId(Integer visitId) {
        return jdbcTemplate.query("SELECT lounge_id FROM lounge_visits WHERE visit_id = ?",
                (resultSet, rowNumber) -> resultSet.getInt("lounge_id"), visitId).stream().findFirst();
    }

    public record ValidityPeriod(LocalDate from, LocalDate until) {}

    public Optional<ValidityPeriod> findValidityPeriod(Integer accessId) {
        return jdbcTemplate.query("SELECT valid_from, valid_until FROM lounge_access WHERE access_id = ?",
                (resultSet, rowNumber) -> new ValidityPeriod(
                        resultSet.getObject("valid_from", LocalDate.class),
                        resultSet.getObject("valid_until", LocalDate.class)), accessId).stream().findFirst();
    }

    public long countOpenVisitsByAccess(Integer accessId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lounge_visits WHERE access_id = ? AND exit_time IS NULL", Long.class, accessId);
        return count == null ? 0 : count;
    }

    public long countOpenVisitsByLounge(Integer loungeId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lounge_visits WHERE lounge_id = ? AND exit_time IS NULL", Long.class, loungeId);
        return count == null ? 0 : count;
    }

    public Integer findCapacity(Integer loungeId) {
        return jdbcTemplate.queryForObject("SELECT capacity FROM lounges WHERE lounge_id = ?", Integer.class, loungeId);
    }

    public LoungeVisit closeVisit(Integer visitId, Instant exitTime) {
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("UPDATE lounge_visits SET exit_time = ? WHERE visit_id = ?");
            FlightRepository.setInstant(statement, 1, exitTime);
            statement.setInt(2, visitId);
            return statement;
        });
        return findById(visitId).orElseThrow(() -> new IllegalStateException("The updated visit could not be retrieved"));
    }
}
