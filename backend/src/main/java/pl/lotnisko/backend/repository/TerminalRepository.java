package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Terminal;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class TerminalRepository {

    private final JdbcTemplate jdbcTemplate;

    public TerminalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT terminal_id, name, terminal_type, status
            FROM terminals
            """;

    private static final RowMapper<Terminal> MAPPER = (resultSet, rowNumber) -> {
        Terminal terminal = new Terminal();
        terminal.setTerminalId(resultSet.getInt("terminal_id"));
        terminal.setName(resultSet.getString("name"));
        terminal.setTerminalType(resultSet.getString("terminal_type"));
        terminal.setStatus(resultSet.getString("status"));
        return terminal;
    };

    public List<Terminal> findAll() {
        return jdbcTemplate.query(SELECT, MAPPER);
    }

    public Optional<Terminal> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE terminal_id = ?", MAPPER, id).stream().findFirst();
    }

    public void update(Terminal terminal) {
        jdbcTemplate.update(
                "UPDATE terminals SET name = ?, terminal_type = ?, status = ? WHERE terminal_id = ?",
                terminal.getName(), terminal.getTerminalType(), terminal.getStatus(), terminal.getTerminalId());
    }

    public Terminal save(Terminal terminal) {
        String sql = """
                INSERT INTO terminals (name, terminal_type, status)
                VALUES (?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            statement.setString(1, terminal.getName());
            statement.setString(2, terminal.getTerminalType());
            statement.setString(3, terminal.getStatus());

            return statement;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();

        if (generatedId == null) {
            throw new IllegalStateException(
                    "The database did not return the generated terminal ID"
            );
        }

        terminal.setTerminalId(generatedId.intValue());
        return terminal;
    }
}