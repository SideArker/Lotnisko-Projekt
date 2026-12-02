package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.model.Terminal;

import java.sql.Statement;
import java.sql.Types;
import java.util.List;

@Repository
public class LoungeRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoungeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT l.lounge_id, l.name AS lounge_name, l.capacity,
                   t.terminal_id, t.name AS terminal_name,
                   t.terminal_type, t.status AS terminal_status
            FROM lounges l
            JOIN terminals t ON t.terminal_id = l.terminal_id
            """;

    private final RowMapper<Lounge> mapper = (resultSet, rowNumber) -> {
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

        return lounge;
    };

    public List<Lounge> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Lounge save(Lounge lounge) {
        if (lounge.getLoungeId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Do not provide loungeId"
            );
        }

        if (lounge.getTerminal() == null
                || lounge.getTerminal().getTerminalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Provide terminal.terminalId"
            );
        }

        if (lounge.getName() == null
                || lounge.getName().isBlank()
                || lounge.getName().length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide a lounge name of up to 255 characters"
            );
        }

        if (lounge.getCapacity() != null && lounge.getCapacity() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Capacity must be positive or null"
            );
        }

        Integer terminalId = lounge.getTerminal().getTerminalId();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM terminals WHERE terminal_id = ?",
                Integer.class,
                terminalId
        );

        if (count == null || count == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The specified terminal does not exist"
            );
        }

        String sql = """
                INSERT INTO lounges (terminal_id, name, capacity)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                statement.setInt(1, terminalId);
                statement.setString(2, lounge.getName());
                statement.setObject(3, lounge.getCapacity(), Types.INTEGER);

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A lounge with this name already exists in this terminal",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated lounge ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE l.lounge_id = ?",
                mapper,
                id.intValue()
        );
    }
}