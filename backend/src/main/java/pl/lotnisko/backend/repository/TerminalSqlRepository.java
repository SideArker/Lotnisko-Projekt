package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Terminal;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import java.sql.PreparedStatement;
import java.sql.Statement;

import java.util.List;

@Repository
public class TerminalSqlRepository {

    private final JdbcTemplate jdbcTemplate;

    public TerminalSqlRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Terminal> findAll() {
        String sql = """
                SELECT terminal_id, name, terminal_type, status
                FROM terminals
                """;

        return jdbcTemplate.query(sql, (wynik, numerWiersza) -> {
            Terminal terminal = new Terminal();
            terminal.setTerminalId(wynik.getInt("terminal_id"));
            terminal.setName(wynik.getString("name"));
            terminal.setTerminalType(wynik.getString("terminal_type"));
            terminal.setStatus(wynik.getString("status"));
            return terminal;
        });
    }

    public Terminal save(Terminal terminal) {
        if (terminal.getTerminalId() != null) {
            throw new IllegalArgumentException(
                    "Przy dodawaniu terminalu nie podawaj ID"
            );
        }

        String sql = """
            INSERT INTO terminals (name, terminal_type, status)
            VALUES (?, ?, ?)
            """;

        KeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            PreparedStatement zapytanie = polaczenie.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            zapytanie.setString(1, terminal.getName());
            zapytanie.setString(2, terminal.getTerminalType());
            zapytanie.setString(3, terminal.getStatus());

            return zapytanie;
        }, klucz);

        Number noweId = klucz.getKey();

        if (noweId == null) {
            throw new IllegalStateException(
                    "Baza nie zwróciła ID nowego terminalu"
            );
        }

        terminal.setTerminalId(noweId.intValue());
        return terminal;
    }

}