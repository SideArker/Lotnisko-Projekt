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

    private final RowMapper<LoungeVisit> mapper = (wynik, numer) -> {
        Country kraj = new Country();
        kraj.setCountryCode(wynik.getString("country_code"));
        kraj.setName(wynik.getString("country_name"));
        kraj.setPhonePrefix(wynik.getString("phone_prefix"));

        Passenger pasazer = new Passenger();
        pasazer.setPassengerId(wynik.getInt("passenger_id"));
        pasazer.setFirstName(wynik.getString("first_name"));
        pasazer.setLastName(wynik.getString("last_name"));
        pasazer.setPhoneNumber(wynik.getString("phone_number"));
        pasazer.setEmail(wynik.getString("email"));
        pasazer.setCitizenshipCountry(kraj);

        LoungeAccess dostep = new LoungeAccess();
        dostep.setAccessId(wynik.getInt("access_id"));
        dostep.setAccessType(wynik.getString("access_type"));
        dostep.setValidFrom(wynik.getObject("valid_from", LocalDate.class));
        dostep.setValidUntil(wynik.getObject("valid_until", LocalDate.class));
        dostep.setPassenger(pasazer);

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

        LoungeVisit wizyta = new LoungeVisit();
        wizyta.setVisitId(wynik.getInt("visit_id"));
        wizyta.setAccess(dostep);
        wizyta.setLounge(salonik);
        wizyta.setEntryTime(
                FlightRepository.odczytajCzas(wynik, "entry_time")
        );
        wizyta.setExitTime(
                FlightRepository.odczytajCzas(wynik, "exit_time")
        );

        return wizyta;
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
                        HttpStatus.NOT_FOUND, "Nie znaleziono wizyty"
                )
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisit save(LoungeVisit wizyta) {
        if (wizyta.getVisitId() != null) {
            blad("Nie podawaj visitId");
        }

        if (wizyta.getAccess() == null
                || wizyta.getAccess().getAccessId() == null
                || wizyta.getLounge() == null
                || wizyta.getLounge().getLoungeId() == null) {
            blad("Podaj access.accessId i lounge.loungeId");
        }

        if (wizyta.getEntryTime() == null) {
            blad("Podaj entryTime");
        }

        if (wizyta.getExitTime() != null
                && wizyta.getExitTime().isBefore(wizyta.getEntryTime())) {
            blad("Wyjscie nie moze byc przed wejsciem");
        }

        Integer dostepId = wizyta.getAccess().getAccessId();
        Integer salonikId = wizyta.getLounge().getLoungeId();

        List<Integer> dostepy = jdbcTemplate.query(
                """
                SELECT access_id FROM lounge_access
                WHERE access_id = ? FOR UPDATE
                """,
                (wynik, numer) -> wynik.getInt("access_id"),
                dostepId
        );

        if (dostepy.isEmpty()) {
            blad("Nie istnieje wskazane uprawnienie");
        }

        zablokujSalonik(salonikId);

        LocalDate[] okres = jdbcTemplate.queryForObject(
                """
                SELECT valid_from, valid_until
                FROM lounge_access WHERE access_id = ?
                """,
                (wynik, numer) -> new LocalDate[]{
                        wynik.getObject("valid_from", LocalDate.class),
                        wynik.getObject("valid_until", LocalDate.class)
                },
                dostepId
        );

        LocalDate dzienWejscia = wizyta.getEntryTime()
                .atOffset(ZoneOffset.UTC).toLocalDate();

        if (okres == null
                || dzienWejscia.isBefore(okres[0])
                || dzienWejscia.isAfter(okres[1])) {
            blad("Uprawnienie nie jest wazne w dniu wejscia");
        }

        if (wizyta.getExitTime() == null) {
            Integer limit = jdbcTemplate.queryForObject(
                    "SELECT capacity FROM lounges WHERE lounge_id = ?",
                    Integer.class,
                    salonikId
            );

            Long zajete = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*) FROM lounge_visits
                    WHERE lounge_id = ? AND exit_time IS NULL
                    """,
                    Long.class,
                    salonikId
            );

            if (limit != null && zajete != null && zajete >= limit) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Salonik jest pelny"
                );
            }
        }

        String sql = """
                INSERT INTO lounge_visits
                    (access_id, lounge_id, entry_time, exit_time)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            zapytanie.setInt(1, dostepId);
            zapytanie.setInt(2, salonikId);
            FlightRepository.ustawCzas(
                    zapytanie, 3, wizyta.getEntryTime()
            );
            FlightRepository.ustawCzas(
                    zapytanie, 4, wizyta.getExitTime()
            );

            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID wizyty");
        }

        return findById(id.intValue());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisit closeVisit(Integer visitId, Instant exitTime) {
        if (exitTime == null) {
            blad("Podaj exitTime");
        }

        List<Integer> saloniki = jdbcTemplate.query(
                "SELECT lounge_id FROM lounge_visits WHERE visit_id = ?",
                (wynik, numer) -> wynik.getInt("lounge_id"),
                visitId
        );

        if (saloniki.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Nie znaleziono wizyty"
            );
        }

        zablokujSalonik(saloniki.getFirst());

        List<Integer> wizyty = jdbcTemplate.query(
                """
                SELECT visit_id FROM lounge_visits
                WHERE visit_id = ? FOR UPDATE
                """,
                (wynik, numer) -> wynik.getInt("visit_id"),
                visitId
        );

        if (wizyty.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Nie znaleziono wizyty"
            );
        }

        LoungeVisit wizyta = findById(visitId);

        if (wizyta.getExitTime() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Wizyta jest juz zamknieta"
            );
        }

        if (exitTime.isBefore(wizyta.getEntryTime())) {
            blad("Wyjscie nie moze byc przed wejsciem");
        }

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    "UPDATE lounge_visits SET exit_time = ? WHERE visit_id = ?"
            );

            FlightRepository.ustawCzas(zapytanie, 1, exitTime);
            zapytanie.setInt(2, visitId);
            return zapytanie;
        });

        return findById(visitId);
    }

    private void zablokujSalonik(Integer id) {
        List<Integer> saloniki = jdbcTemplate.query(
                "SELECT lounge_id FROM lounges WHERE lounge_id = ? FOR UPDATE",
                (wynik, numer) -> wynik.getInt("lounge_id"),
                id
        );

        if (saloniki.isEmpty()) {
            blad("Nie istnieje wskazany salonik");
        }
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}