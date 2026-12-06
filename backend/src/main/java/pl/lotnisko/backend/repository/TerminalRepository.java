package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Terminal;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class TerminalRepository {

    private final JdbcTemplate jdbcTemplate;

    public TerminalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Terminal> findAll() {
        String sql = """
                SELECT terminal_id, name, terminal_type, status
                FROM terminals
                """;

        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> {
            Terminal terminal = new Terminal();
            terminal.setTerminalId(resultSet.getInt("terminal_id"));
            terminal.setName(resultSet.getString("name"));
            terminal.setTerminalType(resultSet.getString("terminal_type"));
            terminal.setStatus(resultSet.getString("status"));
            return terminal;
        });
    }

    public Terminal save(Terminal terminal) {
        if (terminal.getTerminalId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Do not provide terminalId when creating a terminal"
            );
        }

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