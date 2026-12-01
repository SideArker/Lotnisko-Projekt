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
public class GateSqlRepository {

    private final JdbcTemplate jdbcTemplate;

    public GateSqlRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT g.gate_id, g.name AS gate_name, g.status AS gate_status,
                   t.terminal_id, t.name AS terminal_name,
                   t.terminal_type, t.status AS terminal_status
            FROM gates g
            JOIN terminals t ON t.terminal_id = g.terminal_id
            """;

    private final RowMapper<Gate> mapper = (wynik, numerWiersza) -> {
        Terminal terminal = new Terminal();
        terminal.setTerminalId(wynik.getInt("terminal_id"));
        terminal.setName(wynik.getString("terminal_name"));
        terminal.setTerminalType(wynik.getString("terminal_type"));
        terminal.setStatus(wynik.getString("terminal_status"));

        Gate bramka = new Gate();
        bramka.setGateId(wynik.getInt("gate_id"));
        bramka.setName(wynik.getString("gate_name"));
        bramka.setStatus(wynik.getString("gate_status"));
        bramka.setTerminal(terminal);
        return bramka;
    };

    public List<Gate> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Gate save(Gate bramka) {
        if (bramka.getGateId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Przy dodawaniu nie podawaj gateId"
            );
        }

        if (bramka.getTerminal() == null
                || bramka.getTerminal().getTerminalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj terminal.terminalId"
            );
        }

        Integer terminalId = bramka.getTerminal().getTerminalId();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM terminals WHERE terminal_id = ?",
                Integer.class,
                terminalId
        );

        if (liczba == null || liczba == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie istnieje wskazany terminal"
            );
        }

        if (bramka.getName() == null || bramka.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj nazwę bramki"
            );
        }

        if (bramka.getStatus() == null) {
            bramka.setStatus("open");
        }

        if (!List.of("open", "closed", "maintenance").contains(bramka.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Niepoprawny status bramki"
            );
        }

        String sql = """
                INSERT INTO gates (terminal_id, name, status)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            zapytanie.setInt(1, terminalId);
            zapytanie.setString(2, bramka.getName());
            zapytanie.setString(3, bramka.getStatus());
            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID bramki");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE g.gate_id = ?",
                mapper,
                id.intValue()
        );
    }
}