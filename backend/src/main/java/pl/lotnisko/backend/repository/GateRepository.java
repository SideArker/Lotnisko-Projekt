package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.model.Terminal;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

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
        Integer terminalId = gate.getTerminal().getTerminalId();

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
    public boolean referenceExists(Integer terminalId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM terminals WHERE terminal_id = ?", Integer.class, terminalId);
        return count != null && count > 0;
    }

    public Optional<Gate> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE g.gate_id = ?", mapper, id).stream().findFirst();
    }

    public boolean lockById(Integer id) {
        return !jdbcTemplate.query(
                "SELECT gate_id FROM gates WHERE gate_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("gate_id"), id).isEmpty();
    }

    public void update(Integer id, Integer terminalId, String name) {
        jdbcTemplate.update("UPDATE gates SET terminal_id = ?, name = ? WHERE gate_id = ?", terminalId, name, id);
    }

    public void updateStatus(Integer id, String status) {
        jdbcTemplate.update("UPDATE gates SET status = ? WHERE gate_id = ?", status, id);
    }

    public long countBoardingFlights(Integer gateId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flights WHERE gate_id = ? AND status = 'boarding'", Long.class, gateId);
        return count == null ? 0 : count;
    }
}
