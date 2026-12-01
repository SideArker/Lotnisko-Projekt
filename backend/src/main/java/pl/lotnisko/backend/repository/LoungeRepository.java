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

    private final RowMapper<Lounge> mapper = (wynik, numerWiersza) -> {
        Terminal terminal = new Terminal();
        terminal.setTerminalId(wynik.getInt("terminal_id"));
        terminal.setName(wynik.getString("terminal_name"));
        terminal.setTerminalType(wynik.getString("terminal_type"));
        terminal.setStatus(wynik.getString("terminal_status"));

        Lounge salonik = new Lounge();
        salonik.setLoungeId(wynik.getInt("lounge_id"));
        salonik.setName(wynik.getString("lounge_name"));
        salonik.setCapacity(wynik.getObject("capacity", Integer.class));
        salonik.setTerminal(terminal);

        return salonik;
    };

    public List<Lounge> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Lounge save(Lounge salonik) {
        if (salonik.getLoungeId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie podawaj loungeId"
            );
        }

        if (salonik.getTerminal() == null
                || salonik.getTerminal().getTerminalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj terminal.terminalId"
            );
        }

        if (salonik.getName() == null
                || salonik.getName().isBlank()
                || salonik.getName().length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Podaj nazwe saloniku do 255 znakow"
            );
        }

        if (salonik.getCapacity() != null && salonik.getCapacity() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pojemnosc musi byc dodatnia albo null"
            );
        }

        Integer terminalId = salonik.getTerminal().getTerminalId();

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

        String sql = """
                INSERT INTO lounges (terminal_id, name, capacity)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                zapytanie.setInt(1, terminalId);
                zapytanie.setString(2, salonik.getName());
                zapytanie.setObject(3, salonik.getCapacity(), Types.INTEGER);

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Salonik o tej nazwie juz istnieje w tym terminalu",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID saloniku");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE l.lounge_id = ?",
                mapper,
                id.intValue()
        );
    }
}