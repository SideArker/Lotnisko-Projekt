package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.model.Terminal;

import java.sql.Statement;
import java.util.List;

@Repository
public class GateRepository {

    private final JdbcTemplate jdbcTemplate;

    public GateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT g.gate_id, g.name AS gate_name, g.status AS gate_status,
                   t.terminal_id, t.name AS terminal_name,
                   t.terminal_type, t.status AS terminal_status
            FROM gates g
            JOIN terminals t ON t.terminal_id = g.terminal_id
            """;

    private final RowMapper<Gate> mapper = (resultSet, rowNumber) -> {
        Terminal terminal = new Terminal();
        terminal.setTerminalId(resultSet.getInt("terminal_id"));
        terminal.setName(resultSet.getString("terminal_name"));
        terminal.setTerminalType(resultSet.getString("terminal_type"));
        terminal.setStatus(resultSet.getString("terminal_status"));

        Gate gate = new Gate();
        gate.setGateId(resultSet.getInt("gate_id"));
        gate.setName(resultSet.getString("gate_name"));
        gate.setStatus(resultSet.getString("gate_status"));
        gate.setTerminal(terminal);
        return gate;
    };

    public List<Gate> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Gate save(Gate gate) {
        if (gate.getGateId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Do not provide gateId when creating a gate"
            );
        }

        if (gate.getTerminal() == null
                || gate.getTerminal().getTerminalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Provide terminal.terminalId"
            );
        }

        Integer terminalId = gate.getTerminal().getTerminalId();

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

        if (gate.getName() == null || gate.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Provide a gate name"
            );
        }

        if (gate.getStatus() == null) {
            gate.setStatus("open");
        }

        if (!List.of("open", "closed", "maintenance").contains(gate.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid gate status"
            );
        }

        String sql = """
                INSERT INTO gates (terminal_id, name, status)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, terminalId);
            statement.setString(2, gate.getName());
            statement.setString(3, gate.getStatus());
            return statement;
        }, keyHolder);

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated gate ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE g.gate_id = ?",
                mapper,
                id.intValue()
        );
    }
}